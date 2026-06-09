/**
 * Ordre des entrées : du plus spécifique au plus général (première règle qui matche gagne).
 * Les `context` en fonction évitent les ambiguïtés avec `/api` qui couvre aussi `/api/conversions`.
 * Order matters: first matching context wins. `/api` must not catch `/api/v1`
 * (some tooling sorts JSON proxy keys alphabetically, which breaks `/api/v1
 */
module.exports = [
  {

    context: (pathname) => pathname.startsWith('/api/ocr'),
    target: 'http://localhost:8087',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/ocr': '/ocr' },
    proxyTimeout: 900000,
    timeout: 900000,
  },
  {
    context: (pathname) => pathname.startsWith('/api/storage'),
    target: 'http://localhost:8090',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/storage': '/storage' },
    proxyTimeout: 900000,
    timeout: 900000,
  },
  {
    context: (pathname) => pathname.startsWith('/api/ai-summary'),
    target: 'http://localhost:8089',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/ai-summary': '/ai-summary' },
    proxyTimeout: 900000,
    timeout: 900000,
  },
  {
    context: (pathname) => pathname.startsWith('/api/conversions'),
    target: 'http://localhost:8086',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/conversions': '/conversions' },
    // LibreOffice (PDF→DOCX / PDF→XLSX en 2 passes) peut dépasser 5–10 min sur gros fichiers
    proxyTimeout: 900000,
    timeout: 900000,
  },
  {
    // Auth direct → auth-service (8081) en dev local ; en prod, l’api-gateway route /api/auth/*
    context: (pathname) => pathname.startsWith('/api/auth'),
    target: 'http://localhost:8081',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/auth': '/auth' },
    proxyTimeout: 60000,
    timeout: 60000,
  },
  {
    // Metadata-service (8088) — /api/v1/* avant le catch-all /api
    context: (pathname) => pathname.startsWith('/api/v1'),
    target: 'http://localhost:8088',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    proxyTimeout: 900000,
    timeout: 900000,
  },
  {
    // Documents direct → document-service (8083), évite les timeouts de l'api-gateway
    context: (pathname) => pathname.startsWith('/api/documents'),
    target: 'http://localhost:8083',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/documents': '/documents' },
    proxyTimeout: 900000,
    timeout: 900000,
  },
  {
    context: (pathname) => pathname.startsWith('/api'),
    target: 'http://localhost:8080',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    proxyTimeout: 900000,
    timeout: 900000,
  },
];
