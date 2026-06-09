# Importe un export Workbench vers la base Docker qualiged_document (port 3307)
# Usage :
#   .\IMPORT-DANS-DOCKER.ps1 -SqlFile "C:\chemin\vers\documents-export.sql"

param(
    [Parameter(Mandatory = $true)]
    [string]$SqlFile
)

$ErrorActionPreference = "Stop"
$container = "qualigedmaster-plateforme-project-1-mysql-1"

if (-not (Test-Path $SqlFile)) {
    Write-Error "Fichier introuvable : $SqlFile"
}

Write-Host "Import de $SqlFile vers qualiged_document (Docker)…"
Get-Content -Raw $SqlFile | docker exec -i $container mysql -uroot -proot qualiged_document

Write-Host "Normalisation owner_id pour admin (userId=1)…"
docker exec $container mysql -uroot -proot qualiged_document -e @"
UPDATE documents SET owner_id = COALESCE(user_id, owner_id, 1), user_id = COALESCE(user_id, owner_id, 1) WHERE owner_id IS NULL OR owner_id <> 1;
UPDATE documents SET deleted = 0 WHERE deleted IS NULL;
"@

Write-Host "Redémarrage document-service…"
docker compose restart document-service

Write-Host "Terminé. Rechargez la page Documents dans le navigateur."
