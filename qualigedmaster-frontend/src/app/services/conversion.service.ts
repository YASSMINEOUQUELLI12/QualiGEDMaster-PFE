import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders, HttpResponse } from '@angular/common/http';
import { Observable, from, throwError } from 'rxjs';
import { catchError, map, mergeMap } from 'rxjs/operators';

export interface ConvertedFileResult {
  blob: Blob;
  fileName: string;
  contentType: string;
}

@Injectable({
  providedIn: 'root'
})
export class ConversionService {
  private readonly apiUrl = '/api/conversions';

  constructor(private http: HttpClient) {}

  /**
   * Envoie un fichier au microservice conversion et retourne le fichier converti.
   */
  /** Indication affichée pendant l’attente (LibreOffice / OCR). */
  waitHint(
    file: File,
    targetFormat: 'PDF' | 'DOCX' | 'XLSX' | 'JPG' | 'PNG' | 'TXT' | 'HTML' | 'CSV'
  ): string {
    const name = file.name.toLowerCase();
    if (name.endsWith('.pdf') && targetFormat === 'XLSX') {
      return 'PDF → Excel : 2 à 5 min (plusieurs étapes LibreOffice)…';
    }
    if (name.endsWith('.pdf') && targetFormat === 'DOCX') {
      return 'PDF → Word : 1 à 3 min…';
    }
    if (name.endsWith('.pdf') && (targetFormat === 'TXT' || targetFormat === 'JPG' || targetFormat === 'PNG')) {
      return 'PDF → export : 1 à 3 min…';
    }
    return 'Conversion en cours (20 s à 2 min, 1re fois souvent plus longue)…';
  }

  convertFile(
    file: File,
    targetFormat: 'PDF' | 'DOCX' | 'XLSX' | 'JPG' | 'PNG' | 'TXT' | 'HTML' | 'CSV'
  ): Observable<ConvertedFileResult> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('targetFormat', targetFormat);
    return this.http
      .post(`${this.apiUrl}/convert-upload`, formData, {
        headers: this.authHeaders(),
        responseType: 'blob',
        observe: 'response' as const
      })
      .pipe(
        map((response: HttpResponse<Blob>) => {
          const blob = response.body ?? new Blob();
          const fallbackName = this.suggestOutputName(file.name, targetFormat);
          const fileName = this.extractFileName(response.headers.get('content-disposition')) || fallbackName;
          return {
            blob,
            fileName,
            contentType: blob.type || response.headers.get('content-type') || 'application/octet-stream'
          };
        }),
        catchError((err: HttpErrorResponse) =>
          from(this.parseBlobError(err)).pipe(mergeMap((msg) => throwError(() => new Error(msg))))
        )
      );
  }

  private authHeaders(): HttpHeaders {
    const token = localStorage.getItem('token') || '';
    return new HttpHeaders({ Authorization: `Bearer ${token}` });
  }

  private async parseBlobError(err: HttpErrorResponse): Promise<string> {
    const parsed = await this.tryParseConversionErrorBody(err);
    if (parsed?.message?.trim()) {
      if (parsed.errorCode === 'ENGINE_ERROR') {
        return `Conversion impossible : ${parsed.message}`;
      }
      return parsed.message;
    }
    if (err.status === 0) {
      return 'Impossible de joindre le service de conversion (réseau ou serveur arrêté).';
    }
    if (err.status === 503) {
      return 'Service de conversion momentanément indisponible. Réessayez dans un instant ou vérifiez que le conteneur conversion-service est démarré.';
    }
    if (err.status === 504) {
      return 'Délai dépassé pendant la conversion (fichier lourd ou LibreOffice lent). Réessayez, ou augmentez les timeouts côté proxy / gateway après redémarrage de ng serve.';
    }
    if (err.status === 422) {
      return 'Ce fichier n’a pas pu être converti (422). Ouvrez l’onglet Réseau → convert-upload → Réponse pour le détail, ou les logs du conversion-service.';
    }
    return `Échec de la conversion (${err.status}).`;
  }

  /** Corps d’erreur JSON (souvent Blob avec responseType: 'blob') ou objet déjà parsé. */
  private async tryParseConversionErrorBody(
    err: HttpErrorResponse
  ): Promise<{ message?: string; errorCode?: string } | null> {
    const e = err.error;
    if (e instanceof Blob) {
      try {
        const text = await e.text();
        if (!text?.trim()) {
          return null;
        }
        return JSON.parse(text) as { message?: string; errorCode?: string };
      } catch {
        return null;
      }
    }
    if (e && typeof e === 'object' && 'message' in e) {
      return e as { message?: string; errorCode?: string };
    }
    return null;
  }

  private extractFileName(contentDisposition: string | null): string | null {
    if (!contentDisposition) {
      return null;
    }
    // Supporte filename="x.pdf" et filename*=UTF-8''x.pdf
    const utf8Match = contentDisposition.match(/filename\*=UTF-8''([^;]+)/i);
    if (utf8Match?.[1]) {
      try {
        return decodeURIComponent(utf8Match[1].replace(/["']/g, ''));
      } catch {
        return utf8Match[1].replace(/["']/g, '');
      }
    }
    const quotedMatch = contentDisposition.match(/filename=\"?([^\";]+)\"?/i);
    return quotedMatch?.[1] || null;
  }

  private suggestOutputName(
    originalName: string,
    targetFormat: 'PDF' | 'DOCX' | 'XLSX' | 'JPG' | 'PNG' | 'TXT' | 'HTML' | 'CSV'
  ): string {
    const base = originalName.replace(/\.[^/.]+$/, '');
    const ext = targetFormat.toLowerCase();
    return `${base}.${ext}`;
  }
}
