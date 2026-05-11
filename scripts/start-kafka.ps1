# Script pour démarrer Kafka et Zookeeper sur Windows
# Place ce script dans C:\PROJECT-GED-ALEXSYS\QualiGEDMaster-Plateforme-PROJECT\scripts\

$KAFKA_HOME = "C:\kafka"

Write-Host "======================================" -ForegroundColor Cyan
Write-Host "  Démarrage de Kafka (Local)" -ForegroundColor Cyan
Write-Host "======================================" -ForegroundColor Cyan

# Vérifier que Kafka existe
if (-not (Test-Path "$KAFKA_HOME\bin\windows")) {
    Write-Host "ERREUR: Kafka non trouvé dans $KAFKA_HOME" -ForegroundColor Red
    Write-Host "Télécharge Kafka depuis: https://kafka.apache.org/downloads" -ForegroundColor Yellow
    Write-Host "Décompresse dans C:\kafka" -ForegroundColor Yellow
    exit 1
}

# Créer le dossier pour les logs Kafka si inexistant
$logDir = "$KAFKA_HOME\kafka-logs"
if (-not (Test-Path $logDir)) {
    New-Item -ItemType Directory -Path $logDir -Force | Out-Null
    Write-Host "Dossier kafka-logs créé" -ForegroundColor Green
}

# Fonction pour démarrer un processus en arrière-plan
function Start-KafkaProcess {
    param(
        [string]$Name,
        [string]$Command,
        [string]$Arguments
    )
    
    Write-Host "Démarrage de $Name..." -ForegroundColor Yellow
    
    $process = Start-Process -FilePath $Command -ArgumentList $Arguments -WindowStyle Minimized -PassThru
    
    Start-Sleep -Seconds 3
    
    if ($process.HasExited) {
        Write-Host "ERREUR: $Name n'a pas démarré correctement" -ForegroundColor Red
        return $null
    } else {
        Write-Host "$Name démarré (PID: $($process.Id))" -ForegroundColor Green
        return $process
    }
}

Write-Host ""
Write-Host "Étape 1/2: Démarrage de Zookeeper..." -ForegroundColor Cyan
$zookeeper = Start-KafkaProcess -Name "Zookeeper" -Command "$KAFKA_HOME\bin\windows\zookeeper-server-start.bat" -Arguments "$KAFKA_HOME\config\zookeeper.properties"

if (-not $zookeeper) {
    Write-Host "Échec du démarrage de Zookeeper" -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "Attente 5 secondes pour Zookeeper..." -ForegroundColor Gray
Start-Sleep -Seconds 5

Write-Host ""
Write-Host "Étape 2/2: Démarrage de Kafka..." -ForegroundColor Cyan
$kafka = Start-KafkaProcess -Name "Kafka" -Command "$KAFKA_HOME\bin\windows\kafka-server-start.bat" -Arguments "$KAFKA_HOME\config\server.properties"

if (-not $kafka) {
    Write-Host "Échec du démarrage de Kafka" -ForegroundColor Red
    Write-Host "Arrêt de Zookeeper..." -ForegroundColor Yellow
    Stop-Process -Id $zookeeper.Id -Force
    exit 1
}

Write-Host ""
Write-Host "======================================" -ForegroundColor Green
Write-Host "  Kafka démarré avec succès!" -ForegroundColor Green
Write-Host "======================================" -ForegroundColor Green
Write-Host ""
Write-Host "Zookeeper: localhost:2181" -ForegroundColor Gray
Write-Host "Kafka: localhost:9092" -ForegroundColor Gray
Write-Host ""
Write-Host "Commandes utiles:" -ForegroundColor Cyan
Write-Host "  - Voir les topics: $KAFKA_HOME\bin\windows\kafka-topics.bat --list --bootstrap-server localhost:9092"
Write-Host "  - Créer un topic: $KAFKA_HOME\bin\windows\kafka-topics.bat --create --topic notifications --bootstrap-server localhost:9092"
Write-Host ""
Write-Host "Pour arrêter: Ferme les fenêtres ou exécute Stop-Kafka.ps1" -ForegroundColor Yellow
Write-Host ""

# Garder le script ouvert
Write-Host "Appuie sur une touche pour fermer ce terminal..." -ForegroundColor Gray
$null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")
