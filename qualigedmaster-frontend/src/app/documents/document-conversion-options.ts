export type ConversionTargetFormat = 'PDF' | 'DOCX' | 'XLSX' | 'JPG' | 'PNG' | 'TXT' | 'HTML' | 'CSV';

export interface DocumentConversionOption {
  target: ConversionTargetFormat;
  label: string;
  hint: string;
}

const PDF_TARGETS: DocumentConversionOption[] = [
  { target: 'DOCX', label: 'Word (DOCX)', hint: 'Document Word éditable' },
  { target: 'XLSX', label: 'Excel (XLSX)', hint: 'Tableur structuré' },
  { target: 'JPG', label: 'Image (JPG)', hint: 'Export image JPEG' },
  { target: 'PNG', label: 'Image (PNG)', hint: 'Export image PNG' },
  { target: 'TXT', label: 'Texte (TXT)', hint: 'Contenu texte brut' }
];

const DOCX_TARGETS: DocumentConversionOption[] = [
  { target: 'PDF', label: 'PDF', hint: 'Document PDF pour diffusion' },
  { target: 'XLSX', label: 'Excel (XLSX)', hint: 'Tableur structuré' },
  { target: 'JPG', label: 'Image (JPG)', hint: 'Export image JPEG' },
  { target: 'PNG', label: 'Image (PNG)', hint: 'Export image PNG' },
  { target: 'TXT', label: 'Texte (TXT)', hint: 'Contenu texte brut' },
  { target: 'HTML', label: 'HTML', hint: 'Page web éditable' }
];

const XLSX_TARGETS: DocumentConversionOption[] = [
  { target: 'PDF', label: 'PDF', hint: 'Classeur figé en PDF' },
  { target: 'DOCX', label: 'Word (DOCX)', hint: 'Document Word éditable' },
  { target: 'JPG', label: 'Image (JPG)', hint: 'Export image JPEG' },
  { target: 'PNG', label: 'Image (PNG)', hint: 'Export image PNG' },
  { target: 'CSV', label: 'CSV', hint: 'Données tabulaires' }
];

const JPG_TARGETS: DocumentConversionOption[] = [
  { target: 'PDF', label: 'PDF', hint: 'Image sur une page PDF' },
  { target: 'DOCX', label: 'Word (DOCX)', hint: 'OCR texte ou image intégrée' },
  { target: 'XLSX', label: 'Excel (XLSX)', hint: 'Image dans une feuille Excel' },
  { target: 'PNG', label: 'Image (PNG)', hint: 'Conversion vers PNG' }
];

const PNG_TARGETS: DocumentConversionOption[] = [
  { target: 'PDF', label: 'PDF', hint: 'Image sur une page PDF' },
  { target: 'DOCX', label: 'Word (DOCX)', hint: 'OCR texte ou image intégrée' },
  { target: 'XLSX', label: 'Excel (XLSX)', hint: 'Image dans une feuille Excel' },
  { target: 'JPG', label: 'Image (JPG)', hint: 'Conversion vers JPEG' }
];

/** Formats cibles proposés selon l'extension du fichier source (aligné sur conversion-service). */
export function getConversionOptionsForFileName(fileName: string | null | undefined): DocumentConversionOption[] {
  if (!fileName?.trim()) {
    return [];
  }
  const ext = extension(fileName);
  switch (ext) {
    case '.pdf':
      return PDF_TARGETS;
    case '.docx':
    case '.doc':
      return DOCX_TARGETS;
    case '.xlsx':
    case '.xls':
      return XLSX_TARGETS;
    case '.jpg':
    case '.jpeg':
      return JPG_TARGETS;
    case '.png':
      return PNG_TARGETS;
    default:
      return [];
  }
}

export function canConvertDocumentFile(fileName: string | null | undefined): boolean {
  return getConversionOptionsForFileName(fileName).length > 0;
}

export interface ConversionSourceDocument {
  currentFileName?: string | null;
  currentVersion?: number;
  type?: string;
  versions?: { versionNumber: number; fileName: string }[];
}

/** Nom du fichier source effectif (version courante). */
export function resolveConversionSourceFileName(doc: ConversionSourceDocument): string | null {
  const direct = doc.currentFileName?.trim();
  if (direct && direct.includes('.')) {
    return direct;
  }
  if (doc.versions?.length && doc.currentVersion) {
    const current = doc.versions.find((v) => v.versionNumber === doc.currentVersion);
    if (current?.fileName?.trim()) {
      return current.fileName;
    }
  }
  if (doc.versions?.length) {
    const latest = [...doc.versions].sort((a, b) => b.versionNumber - a.versionNumber)[0];
    if (latest?.fileName?.trim()) {
      return latest.fileName;
    }
  }
  return direct || null;
}

/** Options de conversion selon le fichier courant du document (extension réelle). */
export function getConversionOptionsForDocument(doc: ConversionSourceDocument): DocumentConversionOption[] {
  const fileName = resolveConversionSourceFileName(doc);
  const fromFile = getConversionOptionsForFileName(fileName);
  if (fromFile.length) {
    return fromFile;
  }
  return getConversionOptionsForFileName(typeToSyntheticFileName(doc.type));
}

export function canConvertDocument(doc: ConversionSourceDocument): boolean {
  return getConversionOptionsForDocument(doc).length > 0;
}

/** Document avec fichier stocké (MinIO ou nom de version courante). */
export function documentHasStoredFile(
  doc: ConversionSourceDocument & { storageObjectKey?: string | null }
): boolean {
  if (doc.storageObjectKey?.trim()) {
    return true;
  }
  return !!resolveConversionSourceFileName(doc);
}

function typeToSyntheticFileName(type?: string | null): string {
  switch ((type || '').trim().toLowerCase()) {
    case 'pdf':
      return 'document.pdf';
    case 'word':
      return 'document.docx';
    case 'excel':
      return 'document.xlsx';
    case 'image':
      return 'document.png';
    default:
      return '';
  }
}

function extension(fileName: string): string {
  const i = fileName.lastIndexOf('.');
  if (i < 0) {
    return '';
  }
  return fileName.substring(i).toLowerCase();
}
