import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface ContentTypeResponse {
  id: number;
  technicalName: string;
  displayName: string;
  description: string;
  status: string;
  isActive: boolean;
  icon?: string;
  color?: string;
  displayOrder?: number;
  parentTypeId?: number;
  parentTypeName?: string;
  modelTechnicalName?: string;
  fields?: MetadataFieldResponse[];
  aspects?: any[];
  sections?: any[];
  createdAt: string;
  updatedAt: string;
  createdBy?: string;
}

export interface MetadataFieldResponse {
  id: number;
  fieldName: string;
  label: string;
  placeholder?: string;
  dataType: string;
  dataTypeLabel?: string;
  uiComponent: string;
  required: boolean;
  searchable?: boolean;
  filterable?: boolean;
  sortable?: boolean;
  indexed?: boolean;
  unique?: boolean;
  readOnly?: boolean;
  hidden?: boolean;
  defaultValue?: string;
  regex?: string;
  regexMessage?: string;
  minValue?: number;
  maxValue?: number;
  minLength?: number;
  maxLength?: number;
  displayOrder?: number;
  section?: string;
  options?: any[];
  validationRules?: any;
  helpText?: string;
  tooltip?: string;
  contentTypeId?: number;
  contentTypeName?: string;
  parentFieldId?: number;
  constraints?: any[];
  createdAt: string;
  updatedAt: string;
}

export interface DynamicFormResponse {
  contentTypeName: string;
  displayName: string;
  sections?: any[];
  fields?: DynamicFieldResponse[];
  validationRules?: any;
  submitEndpoint?: string;
  updateEndpoint?: string;
}

export interface DynamicFieldResponse {
  fieldName: string;
  label: string;
  placeholder?: string;
  dataType: string;
  uiComponent: string;
  required: boolean;
  section?: string;
  displayOrder?: number;
  options?: any[];
  defaultValue?: string;
  regex?: string;
  regexMessage?: string;
  minValue?: number;
  maxValue?: number;
  minLength?: number;
  maxLength?: number;
  helpText?: string;
  tooltip?: string;
  readOnly?: boolean;
  hidden?: boolean;
}

export interface ContentTypeRequest {
  technicalName: string;
  displayName: string;
  description?: string;
  icon?: string;
  color?: string;
  displayOrder?: number;
  parentTypeId?: number;
  /** Required by API on create; must match an existing metadata model technical name. */
  modelTechnicalName?: string;
}

export interface MetadataModelResponse {
  id: number;
  technicalName: string;
  namespace: string;
  description?: string;
  version?: string;
  status?: string;
  isActive?: boolean;
}

export interface MetadataFieldRequest {
  fieldName: string;
  label: string;
  dataType: string;
  uiComponent: string;
  placeholder?: string;
  helpText?: string;
  tooltip?: string;
  required?: boolean;
  searchable?: boolean;
  filterable?: boolean;
  sortable?: boolean;
  indexed?: boolean;
  unique?: boolean;
  readOnly?: boolean;
  hidden?: boolean;
  defaultValue?: string;
  regex?: string;
  regexMessage?: string;
  minValue?: number;
  maxValue?: number;
  minLength?: number;
  maxLength?: number;
  displayOrder?: number;
  section?: string;
  options?: any[];
  contentTypeId?: number;
  contentTypeName?: string;
  parentFieldId?: number;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class MetadataService {
  private apiUrl = '/api/v1';

  constructor(private http: HttpClient) {}

  private getHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');
    return new HttpHeaders({
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
    });
  }

  // Content Types
  getAllContentTypes(page: number = 0, size: number = 20): Observable<PageResponse<ContentTypeResponse>> {
    return this.http.get<PageResponse<ContentTypeResponse>>(
      `${this.apiUrl}/content-types?page=${page}&size=${size}`,
      { headers: this.getHeaders() }
    );
  }

  getContentTypeById(id: number): Observable<ContentTypeResponse> {
    return this.http.get<ContentTypeResponse>(
      `${this.apiUrl}/content-types/${id}`,
      { headers: this.getHeaders() }
    );
  }

  getContentTypeByName(technicalName: string): Observable<ContentTypeResponse> {
    return this.http.get<ContentTypeResponse>(
      `${this.apiUrl}/content-types/by-name/${technicalName}`,
      { headers: this.getHeaders() }
    );
  }

  createContentType(request: ContentTypeRequest): Observable<ContentTypeResponse> {
    return this.http.post<ContentTypeResponse>(
      `${this.apiUrl}/content-types`,
      request,
      { headers: this.getHeaders() }
    );
  }

  updateContentType(id: number, request: ContentTypeRequest): Observable<ContentTypeResponse> {
    return this.http.put<ContentTypeResponse>(
      `${this.apiUrl}/content-types/${id}`,
      request,
      { headers: this.getHeaders() }
    );
  }

  deleteContentType(id: number): Observable<void> {
    return this.http.delete<void>(
      `${this.apiUrl}/content-types/${id}`,
      { headers: this.getHeaders() }
    );
  }

  getAllMetadataModels(page: number = 0, size: number = 200): Observable<PageResponse<MetadataModelResponse>> {
    return this.http.get<PageResponse<MetadataModelResponse>>(
      `${this.apiUrl}/models?page=${page}&size=${size}`,
      { headers: this.getHeaders() }
    );
  }

  // Metadata Fields
  getFieldsByContentTypeName(contentTypeName: string): Observable<MetadataFieldResponse[]> {
    return this.http.get<MetadataFieldResponse[]>(
      `${this.apiUrl}/fields/by-content-type/${contentTypeName}`,
      { headers: this.getHeaders() }
    );
  }

  getFieldsByContentTypeId(contentTypeId: number): Observable<MetadataFieldResponse[]> {
    return this.http.get<MetadataFieldResponse[]>(
      `${this.apiUrl}/fields/by-content-type-id/${contentTypeId}`,
      { headers: this.getHeaders() }
    );
  }

  getFieldById(id: number): Observable<MetadataFieldResponse> {
    return this.http.get<MetadataFieldResponse>(
      `${this.apiUrl}/fields/${id}`,
      { headers: this.getHeaders() }
    );
  }

  createField(request: MetadataFieldRequest): Observable<MetadataFieldResponse> {
    return this.http.post<MetadataFieldResponse>(
      `${this.apiUrl}/fields`,
      request,
      { headers: this.getHeaders() }
    );
  }

  updateField(id: number, request: MetadataFieldRequest): Observable<MetadataFieldResponse> {
    return this.http.put<MetadataFieldResponse>(
      `${this.apiUrl}/fields/${id}`,
      request,
      { headers: this.getHeaders() }
    );
  }

  deleteField(id: number): Observable<void> {
    return this.http.delete<void>(
      `${this.apiUrl}/fields/${id}`,
      { headers: this.getHeaders() }
    );
  }

  // Dynamic Forms
  getDynamicForm(contentTypeName: string): Observable<DynamicFormResponse> {
    return this.http.get<DynamicFormResponse>(
      `${this.apiUrl}/forms/content-type/${contentTypeName}`,
      { headers: this.getHeaders() }
    );
  }

  getDynamicFormWithAspects(contentTypeName: string): Observable<DynamicFormResponse> {
    return this.http.get<DynamicFormResponse>(
      `${this.apiUrl}/forms/content-type/${contentTypeName}/with-aspects`,
      { headers: this.getHeaders() }
    );
  }
}
