import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { StorageFileInfo, StorageService } from '../services/storage.service';
import { DocumentModel, DocumentService } from '../services/document.service';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';

export interface StorageActivityItem {
  kind: 'upload' | 'conversion';
  title: string;
  fileName: string;
  at: Date;
}

export interface StorageTypeSlice {
  key: 'documents' | 'images' | 'other';
  label: string;
  count: number;
  percent: number;
  color: string;
}

@Component({
  selector: 'app-storage',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './storage.component.html',
  styleUrls: ['./storage.component.scss']
})
export class StorageComponent implements OnInit {
  readonly defaultTotalStorageBytes = 500 * 1024 * 1024 * 1024;

  readonly periodOptions = [
    { value: 7, label: '7 derniers jours' },
    { value: 30, label: '30 derniers jours' },
    { value: 90, label: '90 derniers jours' },
    { value: 365, label: '12 derniers mois' }
  ];

  loading = false;
  errorMessage = '';
  periodDays = 7;
  showAllActivity = false;

  bucketName = 'qualiged-files';
  totalStorageBytes = 0;
  usedStorageBytes = 0;
  freeStorageBytes = 0;
  usedPercentFromServer = 0;
  statsCapacityFromServer = false;
  statsLoaded = false;
  minioObjectCount = 0;
  conversionCount = 0;
  lastActivityAt: Date | null = null;

  private allActivities: StorageActivityItem[] = [];
  typeSlices: StorageTypeSlice[] = [];
  typeDonutGradient = 'conic-gradient(#e8e2d8 0% 100%)';

  constructor(
    private storageService: StorageService,
    private documentService: DocumentService
  ) {}

  ngOnInit(): void {
    this.loadDashboard();
  }

  loadDashboard(): void {
    this.loading = true;
    this.errorMessage = '';
    forkJoin({
      stats: this.storageService.getStats().pipe(
        catchError(() =>
          of({
            bucket: this.bucketName,
            usedBytes: 0,
            totalBytes: 0,
            freeBytes: 0,
            usedPercent: 0,
            objectCount: 0,
            capacityFromServer: false
          })
        )
      ),
      docs: this.documentService.getDocuments({ page: 0, size: 500, deleted: false }).pipe(
        catchError(() => of({ items: [] as DocumentModel[], page: 0, size: 0, totalElements: 0, totalPages: 0 }))
      ),
      files: this.storageService.listFiles().pipe(
        catchError(() => of({ bucket: this.bucketName, count: 0, files: [] as StorageFileInfo[] }))
      )
    }).subscribe({
      next: ({ stats, docs, files }) => {
        this.bucketName = stats.bucket || this.bucketName;
        this.usedStorageBytes = stats.usedBytes ?? 0;
        const serverTotal = stats.totalBytes ?? 0;
        this.totalStorageBytes = serverTotal > 0 ? serverTotal : this.defaultTotalStorageBytes;
        this.freeStorageBytes = Math.max(0, this.totalStorageBytes - this.usedStorageBytes);
        this.usedPercentFromServer = stats.usedPercent ?? 0;
        this.statsCapacityFromServer = stats.capacityFromServer ?? false;
        this.minioObjectCount = stats.objectCount ?? files.count ?? (files.files?.length || 0);
        this.conversionCount = (docs.items || []).reduce(
          (acc, d) => acc + (d.versions || []).filter((v) => v.versionOrigin === 'CONVERSION' || v.conversionTargetFormat).length,
          0
        );
        this.allActivities = this.buildActivities(docs.items || []);
        this.lastActivityAt = this.computeLastActivity(this.allActivities);
        this.typeSlices = this.buildTypeBreakdown(files.files || [], docs.items || []);
        this.typeDonutGradient = this.buildTypeDonutGradient(this.typeSlices);
        this.statsLoaded = true;
        this.loading = false;
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors du chargement du tableau de bord storage';
        this.loading = false;
      }
    });
  }

  onPeriodChange(event: Event): void {
    const value = Number((event.target as HTMLSelectElement).value);
    this.periodDays = Number.isFinite(value) ? value : 7;
    this.showAllActivity = false;
  }

  toggleShowAllActivity(): void {
    this.showAllActivity = !this.showAllActivity;
  }

  get usedPercent(): number {
    if (!this.statsLoaded || !this.totalStorageBytes) {
      return 0;
    }
    if (this.statsCapacityFromServer && this.usedPercentFromServer > 0) {
      return Math.min(100, this.usedPercentFromServer);
    }
    return Math.min(100, (this.usedStorageBytes / this.totalStorageBytes) * 100);
  }

  get usedSpaceLabel(): string {
    if (!this.statsLoaded) {
      return '…';
    }
    return `${this.formatBytes(this.usedStorageBytes)} / ${this.formatBytes(this.totalStorageBytes)}`;
  }

  get freeSpaceLabel(): string {
    if (!this.statsLoaded) {
      return '…';
    }
    return this.formatBytes(this.freeStorageBytes);
  }

  get documentsStoredLabel(): string {
    const n = this.minioObjectCount;
    return n <= 1 ? `${n} objet` : `${n} objets`;
  }

  get conversionsLabel(): string {
    const n = this.conversionCount;
    return n <= 1 ? `${n} conversion` : `${n} conversions`;
  }

  get filteredActivities(): StorageActivityItem[] {
    const cutoff = Date.now() - this.periodDays * 86400000;
    return this.allActivities.filter((a) => a.at.getTime() >= cutoff);
  }

  get visibleActivities(): StorageActivityItem[] {
    const list = this.filteredActivities;
    return this.showAllActivity ? list : list.slice(0, 4);
  }

  get typeTotal(): number {
    return this.typeSlices.reduce((sum, s) => sum + s.count, 0);
  }

  get spaceDonutStyle(): Record<string, string> {
    const used = this.usedPercent;
    const free = Math.max(0, 100 - used);
    return {
      background: `conic-gradient(#c99700 0% ${used}%, #e8e2d8 ${used}% 100%)`
    };
  }

  formatRelativeActivity(date: Date | null): string {
    if (!date) {
      return '';
    }
    const diffInMs = Date.now() - date.getTime();
    if (diffInMs < 0) {
      return "À l'instant";
    }
    const diffInMinutes = Math.floor(diffInMs / 60000);
    const diffInHours = Math.floor(diffInMs / 3600000);
    const diffInDays = Math.floor(diffInMs / 86400000);

    if (diffInMinutes < 1) {
      return "À l'instant";
    }
    if (diffInMinutes < 60) {
      return diffInMinutes <= 1 ? 'Il y a 1 minute' : `Il y a ${diffInMinutes} minutes`;
    }
    if (diffInHours < 24) {
      return diffInHours <= 1 ? 'Il y a 1 heure' : `Il y a ${diffInHours} heures`;
    }
    if (diffInDays === 1) {
      return 'Hier';
    }
    return diffInDays <= 1 ? 'Il y a 1 jour' : `Il y a ${diffInDays} jours`;
  }

  formatActivityTime(date: Date): string {
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${pad(date.getHours())}:${pad(date.getMinutes())}`;
  }

  activityIcon(kind: StorageActivityItem['kind']): string {
    return kind === 'conversion' ? 'conversion' : 'upload';
  }

  private buildActivities(documents: DocumentModel[]): StorageActivityItem[] {
    const items: StorageActivityItem[] = [];

    for (const doc of documents) {
      for (const v of doc.versions || []) {
        if (!v.uploadedAt) {
          continue;
        }
        const at = new Date(v.uploadedAt);
        if (Number.isNaN(at.getTime())) {
          continue;
        }
        const isConversion = v.versionOrigin === 'CONVERSION' || !!v.conversionTargetFormat;
        items.push({
          kind: isConversion ? 'conversion' : 'upload',
          title: isConversion ? 'Conversion' : 'Upload document',
          fileName: v.fileName || doc.currentFileName || doc.title,
          at
        });
      }

      if (doc.dateCreation && (!doc.versions || !doc.versions.length)) {
        const at = new Date(doc.dateCreation);
        if (!Number.isNaN(at.getTime())) {
          items.push({
            kind: 'upload',
            title: 'Upload document',
            fileName: doc.currentFileName || doc.title,
            at
          });
        }
      }
    }

    const seen = new Set<string>();
    return items
      .sort((a, b) => b.at.getTime() - a.at.getTime())
      .filter((item) => {
        const key = `${item.kind}|${item.fileName}|${item.at.getTime()}`;
        if (seen.has(key)) {
          return false;
        }
        seen.add(key);
        return true;
      });
  }

  private computeLastActivity(activities: StorageActivityItem[]): Date | null {
    if (!activities.length) {
      return null;
    }
    return activities[0].at;
  }

  private buildTypeBreakdown(files: StorageFileInfo[], documents: DocumentModel[]): StorageTypeSlice[] {
    let docCount = 0;
    let imageCount = 0;
    let otherCount = 0;

    const countFile = (name: string) => {
      const ext = (name.split('.').pop() || '').toLowerCase();
      if (['png', 'jpg', 'jpeg', 'gif', 'webp', 'svg', 'bmp'].includes(ext)) {
        imageCount++;
      } else if (['pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 'csv'].includes(ext)) {
        docCount++;
      } else {
        otherCount++;
      }
    };

    const validFiles = files.filter((f) => this.storageService.isDocumentStorageFile(f.objectName));
    if (validFiles.length) {
      validFiles.forEach((f) => countFile(f.objectName));
    } else {
      for (const doc of documents) {
        const name = doc.currentFileName || doc.title || '';
        if (name) {
          countFile(name);
        }
        for (const v of doc.versions || []) {
          if (v.fileName) {
            countFile(v.fileName);
          }
        }
      }
    }

    const total = docCount + imageCount + otherCount;
    const pct = (n: number) => (total ? Math.round((n / total) * 1000) / 10 : 0);

    return [
      { key: 'documents', label: 'Documents', count: docCount, percent: pct(docCount), color: '#c99700' },
      { key: 'images', label: 'Images', count: imageCount, percent: pct(imageCount), color: '#d4a574' },
      { key: 'other', label: 'Autres', count: otherCount, percent: pct(otherCount), color: '#e8e2d8' }
    ];
  }

  private buildTypeDonutGradient(slices: StorageTypeSlice[]): string {
    const total = slices.reduce((sum, s) => sum + s.count, 0);
    if (!total) {
      return 'conic-gradient(#e8e2d8 0% 100%)';
    }
    let cursor = 0;
    const parts: string[] = [];
    for (const slice of slices) {
      if (!slice.count) {
        continue;
      }
      const slicePercent = (slice.count / total) * 100;
      const end = cursor + slicePercent;
      parts.push(`${slice.color} ${cursor}% ${end}%`);
      cursor = end;
    }
    return `conic-gradient(${parts.join(', ')})`;
  }

  formatBytes(value: number): string {
    if (!value) {
      return '0 B';
    }
    const units = ['B', 'KB', 'MB', 'GB', 'TB'];
    const idx = Math.min(Math.floor(Math.log(value) / Math.log(1024)), units.length - 1);
    const num = value / Math.pow(1024, idx);
    return `${num.toFixed(num >= 10 || idx === 0 ? 0 : 1)} ${units[idx]}`;
  }
}
