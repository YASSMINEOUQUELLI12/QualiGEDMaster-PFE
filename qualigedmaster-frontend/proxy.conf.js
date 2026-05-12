/**
 * Order matters: first matching context wins. Auth must be before the generic /api rule.
 */
const PROXY_CONFIG = [
  {
    context: ['/api/auth'],
    target: 'http://localhost:8081',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/auth': '/auth' },
  },
  {
    context: ['/api'],
    target: 'http://localhost:8080',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    // DOCX→PDF (LibreOffice) peut prendre plusieurs minutes ; défaut trop bas → 504 côté navigateur
    proxyTimeout: 300000,
    timeout: 300000,
  },
];

module.exports = PROXY_CONFIG;
