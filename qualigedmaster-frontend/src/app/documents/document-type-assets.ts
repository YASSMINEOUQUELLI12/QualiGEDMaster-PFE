/** Icônes locales servies depuis `src/assets` (build → `/assets/…`). */
export const DOCUMENT_TYPE_ASSETS = {
  all: '/assets/icon-folder.svg',
  word: '/assets/wordlogo.png',
  pdf: '/assets/pfd.png',
  image: '/assets/image%20(3).png',
  excel: '/assets/excel.png'
} as const;

export const CONVERSION_BANNER_ASSETS = {
  word: DOCUMENT_TYPE_ASSETS.word,
  pdf: DOCUMENT_TYPE_ASSETS.pdf,
  image: DOCUMENT_TYPE_ASSETS.image,
  excel: DOCUMENT_TYPE_ASSETS.excel
} as const;
