# Script pour arrêter Kafka et Zookeeper
Write-Host "Arrêt de Kafka et Zookeeper..." -ForegroundColor Yellow

# Trouver et arrêter les processus Kafka
$kafkaProcesses = Get-Process | Where-Object { $_.ProcessName -like "*kafka*" }
$zookeeperProcesses = Get-Process | Where-Object { $_.ProcessName -like "*zookeeper*" }

if ($kafkaProcesses) {
    $kafkaProcesses | ForEach-Object {
        Write-Host "Arrêt de Kafka (PID: $($_.Id))" -ForegroundColor Red
        Stop-Process -Id $_.Id -Force
    }
} else {
    Write-Host "Aucun processus Kafka trouvé" -ForegroundColor Gray
}

if ($zookeeperProcesses) {
    $zookeeperProcesses | ForEach-Object {
        Write-Host "Arrêt de Zookeeper (PID: $($_.Id))" -ForegroundColor Red
        Stop-Process -Id $_.Id -Force
    }
} else {
    Write-Host "Aucun processus Zookeeper trouvé" -ForegroundColor Gray
}

Write-Host ""
Write-Host "Kafka et Zookeeper arrêtés" -ForegroundColor Green
