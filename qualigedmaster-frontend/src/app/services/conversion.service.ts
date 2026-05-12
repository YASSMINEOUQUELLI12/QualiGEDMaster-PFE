import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Observable, from, throwError } from 'rxjs';
import { catchError, mergeMap } from 'rxjs/operators';

@Injectable({
  providedIn: 'root'
})
export class ConversionService {
  private readonly apiUrl = '/api/conversions';

  constructor(private http: HttpClient) {}

  /**
   * Envoie un fichier .docx au microservice conversion et retourne le PDF (blob).
   */
  convertDocxUploadToPdf(file: File): Observable<Blob> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http
      .post(`${this.apiUrl}/convert-upload`, formData, {
        headers: this.authHeaders(),
        responseType: 'blob'
      })
      .pipe(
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
    const blob = err.error;
    if (blob instanceof Blob) {
      try {
        const text = await blob.text();
        const parsed = JSON.parse(text) as { message?: string };
        if (parsed?.message) {
          return parsed.message;
        }
      } catch {
        /* pas du JSON */
      }
    }
    if (err.status === 0) {
      return 'Impossible de joindre le service de conversion (réseau ou serveur arrêté).';
    }
    return `Échec de la conversion (${err.status}).`;
  }
}
