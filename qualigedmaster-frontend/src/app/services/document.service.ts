import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export type DocumentStatus = 'EN_ATTENTE' | 'VALIDE' | 'REJETE';

export interface DocumentVersion {
  id: number;
  versionNumber: number;
  fileName: string;
  uploadedAt: string;
}

export interface DocumentModel {
  id: number;
  title: string;
  type: string;
  author: string;
  dateCreation: string;
  statut: DocumentStatus;
  currentVersion: number;
  currentFileName: string | null;
  versions: DocumentVersion[];
}

@Injectable({
  providedIn: 'root'
})
export class DocumentService {
  private readonly apiUrl = '/api/documents';

  constructor(private http: HttpClient) {}

  getDocuments(title?: string, type?: string): Observable<DocumentModel[]> {
    const params = new URLSearchParams();
    if (title) params.append('title', title);
    if (type) params.append('type', type);
    const query = params.toString();
    const url = query ? `${this.apiUrl}?${query}` : this.apiUrl;
    return this.http.get<DocumentModel[]>(url, { headers: this.buildHeaders() });
  }

  createDocument(payload: { title: string; type: string; author: string }): Observable<DocumentModel> {
    return this.http.post<DocumentModel>(this.apiUrl, payload, { headers: this.buildHeaders() });
  }

  uploadDocument(id: number, file: File): Observable<DocumentModel> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<DocumentModel>(`${this.apiUrl}/${id}/upload`, formData, { headers: this.buildHeaders() });
  }

  changeStatus(id: number, statut: DocumentStatus): Observable<DocumentModel> {
    return this.http.patch<DocumentModel>(`${this.apiUrl}/${id}/status`, { statut }, { headers: this.buildHeaders() });
  }

  deleteDocument(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`, { headers: this.buildHeaders() });
  }

  private buildHeaders(): HttpHeaders {
    const token = localStorage.getItem('token') || '';
    return new HttpHeaders({
      Authorization: `Bearer ${token}`
    });
  }
}
