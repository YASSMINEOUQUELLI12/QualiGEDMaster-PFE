import { Injectable } from '@angular/core';
import { HttpClient, HttpEvent, HttpHeaders, HttpParams, HttpRequest } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';

/** Préfixe logique des fichiers créés via Documents (MinIO). */
export const DOCUMENTS_OBJECT_PREFIX = 'documents/';

export interface StorageFileInfo {
  objectName: string;
  size: number;
  lastModified: string;
}

export interface StorageFileListResponse {
  bucket: string;
  count: number;
  files: StorageFileInfo[];
}

export interface StorageStatsResponse {
  bucket: string;
  usedBytes: number;
  totalBytes: number;
  freeBytes: number;
  usedPercent: number;
  objectCount: number;
  capacityFromServer?: boolean;
}

export interface StorageUploadResponse {
  objectName: string;
  originalFilename: string;
  contentType: string;
  size: number;
  bucket: string;
}

export interface StorageFileUrlResponse {
  objectName: string;
  url: string;
  expirySeconds: number;
}

@Injectable({
  providedIn: 'root'
})
export class StorageService {
  private readonly apiUrl = '/api/storage';

  constructor(private http: HttpClient) {}

  getStats(): Observable<StorageStatsResponse> {
    return this.http.get<StorageStatsResponse>(`${this.apiUrl}/stats`, { headers: this.authHeaders() }).pipe(
      map((raw) => ({
        bucket: raw.bucket,
        usedBytes: raw.usedBytes ?? 0,
        totalBytes: raw.totalBytes ?? 0,
        freeBytes: raw.freeBytes ?? 0,
        usedPercent: raw.usedPercent ?? 0,
        objectCount: raw.objectCount ?? 0,
        capacityFromServer: raw.capacityFromServer ?? false
      }))
    );
  }

  listFiles(): Observable<StorageFileListResponse> {
    return this.http.get<StorageFileListResponse>(`${this.apiUrl}/files`, { headers: this.authHeaders() }).pipe(
      map((resp) => ({
        bucket: resp.bucket,
        count: resp.count,
        files: (resp.files || []).map((f) => this.normalizeFileInfo(f))
      }))
    );
  }

  /** Clé MinIO affichable (exclut les chemins disque locaux legacy). */
  isDocumentStorageFile(objectName: string): boolean {
    const key = this.normalizeObjectKey(objectName);
    if (!key) {
      return false;
    }
    if (key.includes('\\') || key.startsWith('./') || key.startsWith('/app/')) {
      return false;
    }
    return true;
  }

  normalizeObjectKey(objectName: string): string {
    if (!objectName) {
      return '';
    }
    let key = objectName.trim();
    try {
      if (key.includes('%')) {
        key = decodeURIComponent(key);
      }
    } catch {
      // keep raw key
    }
    if (!key.includes('/') && key.startsWith('documents_2F')) {
      key = key.replace(/_2F/gi, '/');
    }
    return key;
  }

  private normalizeFileInfo(raw: StorageFileInfo & { object_name?: string }): StorageFileInfo {
    return {
      objectName: (raw.objectName || raw.object_name || '').trim(),
      size: raw.size ?? 0,
      lastModified: this.normalizeLastModified(raw.lastModified)
    };
  }

  private normalizeLastModified(value: string | number | undefined): string {
    if (value == null) {
      return '';
    }
    if (typeof value === 'number') {
      return new Date(value).toISOString();
    }
    return String(value);
  }

  uploadFile(file: File): Observable<HttpEvent<StorageUploadResponse>> {
    const formData = new FormData();
    formData.append('file', file);
    // Generic = type du corps de la requête (FormData), pas la réponse JSON
    const req = new HttpRequest<FormData>('POST', `${this.apiUrl}/upload`, formData, {
      headers: this.authHeaders(),
      reportProgress: true
    });
    return this.http.request<StorageUploadResponse>(req);
  }

  downloadFile(objectName: string): Observable<Blob> {
    const params = new HttpParams().set('key', objectName);
    return this.http
      .get(`${this.apiUrl}/download`, {
        params,
        headers: this.authHeaders(),
        responseType: 'blob',
        observe: 'response'
      })
      .pipe(
        map((res) => {
          const body = res.body ?? new Blob();
          const headerType = res.headers.get('Content-Type')?.split(';')[0]?.trim();
          if (headerType && (!body.type || body.type === 'application/octet-stream')) {
            return new Blob([body], { type: headerType });
          }
          return body;
        })
      );
  }

  getFileUrl(objectName: string): Observable<StorageFileUrlResponse> {
    return this.http.get<StorageFileUrlResponse>(`${this.apiUrl}/url/${encodeURIComponent(objectName)}`, {
      headers: this.authHeaders()
    });
  }

  deleteFile(objectName: string): Observable<void> {
    const params = new HttpParams().set('key', objectName);
    return this.http.delete<void>(`${this.apiUrl}/file`, { params, headers: this.authHeaders() });
  }

  private authHeaders(): HttpHeaders {
    const token = localStorage.getItem('token') || '';
    return new HttpHeaders({
      Authorization: `Bearer ${token}`
    });
  }
}
