import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { PageResponse } from './metadata.service';

/** Aligné sur `/api/v1/models-manager` (metadata-service). */
export type MmModelStatus = 'DRAFT' | 'ACTIVE' | 'DISABLED';
export type MmPropertyOwnerType = 'DOCUMENT_TYPE' | 'ASPECT';
export type MmConstraintType = 'LIST' | 'REGEX' | 'MINMAX';
export type MmAssociationType = 'PEER' | 'CHILD';

export interface MmModelResponse {
  id: number;
  name: string;
  code: string;
  namespace: string;
  description?: string;
  version?: string;
  status: MmModelStatus;
  active: boolean;
  createdAt: string;
}

export interface MmModelRequestBody {
  name: string;
  code: string;
  namespace: string;
  description?: string;
  version?: string;
  status?: MmModelStatus;
  active?: boolean;
}

export interface MmDocumentTypeResponse {
  id: number;
  modelId: number;
  name: string;
  code: string;
  parentTypeId?: number | null;
  description?: string;
  creatable?: boolean;
  archiveable?: boolean;
  versionable?: boolean;
}

export interface MmDocumentTypeRequestBody {
  name: string;
  code: string;
  parentTypeId?: number | null;
  description?: string;
  creatable?: boolean;
  archiveable?: boolean;
  versionable?: boolean;
}

export interface MmAspectResponse {
  id: number;
  modelId: number;
  name: string;
  code: string;
  description?: string;
}

export interface MmAspectRequestBody {
  name: string;
  code: string;
  description?: string;
}

export interface MmPropertyResponse {
  id: number;
  ownerType: MmPropertyOwnerType;
  ownerId: number;
  name: string;
  code: string;
  dataType: string;
  required?: boolean;
  searchable?: boolean;
  indexed?: boolean;
  multiple?: boolean;
  uniqueField?: boolean;
  defaultValue?: string;
  displayOrder?: number | null;
  uiHint?: string;
  inherited?: boolean;
}

export interface MmPropertyRequestBody {
  ownerType: MmPropertyOwnerType;
  ownerId: number;
  name: string;
  code: string;
  dataType: string;
  required?: boolean;
  searchable?: boolean;
  indexed?: boolean;
  multiple?: boolean;
  uniqueField?: boolean;
  defaultValue?: string;
  displayOrder?: number;
  uiHint?: string;
}

export interface MmConstraintResponse {
  id: number;
  propertyId: number;
  constraintType: MmConstraintType;
  valuesJson?: string;
  regexPattern?: string;
  minValue?: number;
  maxValue?: number;
  errorMessage?: string;
}

export interface MmConstraintRequestBody {
  propertyId: number;
  constraintType: MmConstraintType;
  valuesJson?: string;
  regexPattern?: string;
  minValue?: number;
  maxValue?: number;
  errorMessage?: string;
}

export interface MmFormResponse {
  id: number;
  typeId: number;
  jsonConfig: string;
}

export interface MmFormRequestBody {
  typeId: number;
  jsonConfig: string;
}

export interface MmAssociationResponse {
  id: number;
  sourceTypeId: number;
  targetTypeId: number;
  associationType: MmAssociationType;
}

export interface MmAssociationRequestBody {
  sourceTypeId: number;
  targetTypeId: number;
  associationType: MmAssociationType;
}

export interface MmMandatoryAspectResponse {
  id: number;
  typeId: number;
  aspectId: number;
  displayOrder?: number | null;
}

export interface MmMandatoryAspectRequestBody {
  typeId: number;
  aspectId: number;
  displayOrder?: number;
}

export interface MmModelVersionResponse {
  id: number;
  modelId: number;
  version?: string;
  exportedJson?: string;
  createdAt: string;
}

@Injectable({ providedIn: 'root' })
export class ModelsManagerApiService {
  private base = '/api/v1/models-manager';

  constructor(private http: HttpClient) {}

  private headers(): HttpHeaders {
    const token = localStorage.getItem('token');
    return new HttpHeaders({
      'Content-Type': 'application/json',
      Authorization: token ? `Bearer ${token}` : ''
    });
  }

  /** Pageable query (Spring default: page, size, sort). */
  private paramsPage(page: number, size: number, query?: string | null): HttpParams {
    let p = new HttpParams().set('page', String(page)).set('size', String(size));
    if (query?.trim()) {
      p = p.set('query', query.trim());
    }
    return p;
  }

  // --- Models ---
  listModels(page = 0, size = 20, query?: string): Observable<PageResponse<MmModelResponse>> {
    return this.http.get<PageResponse<MmModelResponse>>(`${this.base}/models`, {
      headers: this.headers(),
      params: this.paramsPage(page, size, query)
    });
  }

  getModel(modelId: number): Observable<MmModelResponse> {
    return this.http.get<MmModelResponse>(`${this.base}/models/${modelId}`, { headers: this.headers() });
  }

  createModel(body: MmModelRequestBody): Observable<MmModelResponse> {
    return this.http.post<MmModelResponse>(`${this.base}/models`, body, { headers: this.headers() });
  }

  updateModel(modelId: number, body: MmModelRequestBody): Observable<MmModelResponse> {
    return this.http.put<MmModelResponse>(`${this.base}/models/${modelId}`, body, { headers: this.headers() });
  }

  deleteModel(modelId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/models/${modelId}`, { headers: this.headers() });
  }

  setModelActive(modelId: number, active: boolean): Observable<MmModelResponse> {
    return this.http.patch<MmModelResponse>(`${this.base}/models/${modelId}/active`, null, {
      headers: this.headers(),
      params: new HttpParams().set('active', String(active))
    });
  }

  setModelStatus(modelId: number, status: MmModelStatus): Observable<MmModelResponse> {
    return this.http.patch<MmModelResponse>(`${this.base}/models/${modelId}/status`, null, {
      headers: this.headers(),
      params: new HttpParams().set('status', status)
    });
  }

  exportModel(modelId: number): Observable<string> {
    return this.http.get(`${this.base}/models/${modelId}/export`, {
      headers: this.headers(),
      responseType: 'text'
    });
  }

  importModelJson(payload: unknown): Observable<MmModelResponse> {
    return this.http.post<MmModelResponse>(`${this.base}/models/import`, payload, {
      headers: this.headers()
    });
  }

  modelVersions(modelId: number, page = 0, size = 20): Observable<PageResponse<MmModelVersionResponse>> {
    return this.http.get<PageResponse<MmModelVersionResponse>>(
      `${this.base}/models/${modelId}/model-versions`,
      { headers: this.headers(), params: this.paramsPage(page, size, null) }
    );
  }

  // --- Types ---
  listTypes(modelId: number, page = 0, size = 50, query?: string): Observable<PageResponse<MmDocumentTypeResponse>> {
    return this.http.get<PageResponse<MmDocumentTypeResponse>>(
      `${this.base}/models/${modelId}/types`,
      { headers: this.headers(), params: this.paramsPage(page, size, query) }
    );
  }

  createType(modelId: number, body: MmDocumentTypeRequestBody): Observable<MmDocumentTypeResponse> {
    return this.http.post<MmDocumentTypeResponse>(`${this.base}/models/${modelId}/types`, body, {
      headers: this.headers()
    });
  }

  getType(typeId: number): Observable<MmDocumentTypeResponse> {
    return this.http.get<MmDocumentTypeResponse>(`${this.base}/types/${typeId}`, { headers: this.headers() });
  }

  updateType(typeId: number, body: MmDocumentTypeRequestBody): Observable<MmDocumentTypeResponse> {
    return this.http.put<MmDocumentTypeResponse>(`${this.base}/types/${typeId}`, body, {
      headers: this.headers()
    });
  }

  deleteType(typeId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/types/${typeId}`, { headers: this.headers() });
  }

  getDynamicForm(typeId: number): Observable<unknown> {
    return this.http.get<unknown>(`${this.base}/types/${typeId}/dynamic-form`, { headers: this.headers() });
  }

  getForm(typeId: number): Observable<MmFormResponse> {
    return this.http.get<MmFormResponse>(`${this.base}/types/${typeId}/forms`, { headers: this.headers() });
  }

  upsertForm(body: MmFormRequestBody): Observable<MmFormResponse> {
    return this.http.put<MmFormResponse>(`${this.base}/forms`, body, { headers: this.headers() });
  }

  deleteForm(formId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/forms/${formId}`, { headers: this.headers() });
  }

  // --- Aspects ---
  listAspects(modelId: number, page = 0, size = 50, query?: string): Observable<PageResponse<MmAspectResponse>> {
    return this.http.get<PageResponse<MmAspectResponse>>(`${this.base}/models/${modelId}/aspects`, {
      headers: this.headers(),
      params: this.paramsPage(page, size, query)
    });
  }

  createAspect(modelId: number, body: MmAspectRequestBody): Observable<MmAspectResponse> {
    return this.http.post<MmAspectResponse>(`${this.base}/models/${modelId}/aspects`, body, {
      headers: this.headers()
    });
  }

  updateAspect(aspectId: number, body: MmAspectRequestBody): Observable<MmAspectResponse> {
    return this.http.put<MmAspectResponse>(`${this.base}/aspects/${aspectId}`, body, { headers: this.headers() });
  }

  getAspect(aspectId: number): Observable<MmAspectResponse> {
    return this.http.get<MmAspectResponse>(`${this.base}/aspects/${aspectId}`, { headers: this.headers() });
  }

  deleteAspect(aspectId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/aspects/${aspectId}`, { headers: this.headers() });
  }

  // --- Properties ---
  listProperties(
    ownerType: MmPropertyOwnerType,
    ownerId: number,
    page = 0,
    size = 100,
    query?: string
  ): Observable<PageResponse<MmPropertyResponse>> {
    let params = new HttpParams()
      .set('ownerType', ownerType)
      .set('ownerId', String(ownerId))
      .set('page', String(page))
      .set('size', String(size));
    if (query?.trim()) {
      params = params.set('query', query.trim());
    }
    return this.http.get<PageResponse<MmPropertyResponse>>(`${this.base}/properties`, {
      headers: this.headers(),
      params
    });
  }

  createProperty(body: MmPropertyRequestBody): Observable<MmPropertyResponse> {
    return this.http.post<MmPropertyResponse>(`${this.base}/properties`, body, { headers: this.headers() });
  }

  getProperty(id: number): Observable<MmPropertyResponse> {
    return this.http.get<MmPropertyResponse>(`${this.base}/properties/${id}`, { headers: this.headers() });
  }

  updateProperty(id: number, body: MmPropertyRequestBody): Observable<MmPropertyResponse> {
    return this.http.put<MmPropertyResponse>(`${this.base}/properties/${id}`, body, { headers: this.headers() });
  }

  deleteProperty(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/properties/${id}`, { headers: this.headers() });
  }

  // --- Constraints ---
  listConstraints(propertyId: number): Observable<MmConstraintResponse[]> {
    return this.http.get<MmConstraintResponse[]>(`${this.base}/properties/${propertyId}/constraints`, {
      headers: this.headers()
    });
  }

  createConstraint(body: MmConstraintRequestBody): Observable<MmConstraintResponse> {
    return this.http.post<MmConstraintResponse>(`${this.base}/constraints`, body, { headers: this.headers() });
  }

  deleteConstraint(constraintId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/constraints/${constraintId}`, { headers: this.headers() });
  }

  // --- Associations ---
  listAssociations(sourceTypeId: number, page = 0, size = 50): Observable<PageResponse<MmAssociationResponse>> {
    return this.http.get<PageResponse<MmAssociationResponse>>(`${this.base}/types/${sourceTypeId}/associations`, {
      headers: this.headers(),
      params: new HttpParams().set('page', String(page)).set('size', String(size))
    });
  }

  createAssociation(body: MmAssociationRequestBody): Observable<MmAssociationResponse> {
    return this.http.post<MmAssociationResponse>(`${this.base}/associations`, body, { headers: this.headers() });
  }

  deleteAssociation(associationId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/associations/${associationId}`, { headers: this.headers() });
  }

  // --- Mandatory aspects ---
  listMandatory(typeId: number): Observable<MmMandatoryAspectResponse[]> {
    return this.http.get<MmMandatoryAspectResponse[]>(`${this.base}/types/${typeId}/mandatory-aspects`, {
      headers: this.headers()
    });
  }

  addMandatory(body: MmMandatoryAspectRequestBody): Observable<MmMandatoryAspectResponse> {
    return this.http.post<MmMandatoryAspectResponse>(`${this.base}/mandatory-aspects`, body, {
      headers: this.headers()
    });
  }

  removeMandatory(typeId: number, aspectId: number): Observable<void> {
    return this.http.delete<void>(
      `${this.base}/types/${typeId}/mandatory-aspects/${aspectId}`,
      { headers: this.headers() }
    );
  }

  searchableFieldCatalog(q?: string): Observable<MmPropertyResponse[]> {
    let params = new HttpParams();
    if (q?.trim()) params = params.set('q', q.trim());
    return this.http.get<MmPropertyResponse[]>(`${this.base}/search/fields`, {
      headers: this.headers(),
      params
    });
  }
}
