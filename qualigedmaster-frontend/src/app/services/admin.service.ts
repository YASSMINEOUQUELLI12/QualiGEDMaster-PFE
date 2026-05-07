import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface PendingUser {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  username: string;
  phone: string;
  department: string;
  jobTitle: string;
  createdAt: string;
}

export interface ApproveUserRequest {
  role: 'USER' | 'ADMIN' | 'AUDITEUR';
}

export interface RejectUserRequest {
  reason?: string;
}

@Injectable({
  providedIn: 'root'
})
export class AdminService {
  private apiUrl = '/api/auth/admin';

  constructor(private http: HttpClient) {}

  getPendingUsers(): Observable<PendingUser[]> {
    return this.http.get<PendingUser[]>(`${this.apiUrl}/pending-users`);
  }

  approveUser(userId: number, role: 'USER' | 'ADMIN' | 'AUDITEUR'): Observable<{ message: string }> {
    const request: ApproveUserRequest = { role };
    return this.http.post<{ message: string }>(`${this.apiUrl}/approve-user/${userId}`, request);
  }

  rejectUser(userId: number, reason?: string): Observable<{ message: string }> {
    const request: RejectUserRequest = { reason };
    return this.http.post<{ message: string }>(`${this.apiUrl}/reject-user/${userId}`, request);
  }
}
