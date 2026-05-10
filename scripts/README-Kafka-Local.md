# Démarrage de Kafka en Local (sans Docker)

## Prérequis

1. **Télécharger Kafka**
   - Va sur https://kafka.apache.org/downloads
   - Télécharge : `kafka_2.13-3.8.1.tgz` (ou version plus récente)
   - Décompresse dans `C:\kafka`

2. **Vérifier Java** installé (JDK 17 ou 21)

## Installation

### Étape 1 : Copier la config

Copie ce fichier dans le dossier Kafka :
```powershell
copy kafka-server-local.properties C:\kafka\config\
```

### Étape 2 : Créer le dossier pour les logs

```powershell
mkdir C:\kafka\kafka-logs
```

## Utilisation

### Démarrer Kafka

Double-clique sur `start-kafka.ps1` ou exécute dans PowerShell :
```powershell
.\start-kafka.ps1
```

Cela lance :
1. Zookeeper (port 2181)
2. Kafka (port 9092)

### Vérifier que Kafka fonctionne

```powershell
# Lister les topics existants
C:\kafka\bin\windows\kafka-topics.bat --list --bootstrap-server localhost:9092

# Créer le topic "notifications" (nécessaire pour le notification-service)
C:\kafka\bin\windows\kafka-topics.bat --create --topic notifications --bootstrap-server localhost:9092 --partitions 1 --replication-factor 1
```

### Arrêter Kafka

Double-clique sur `stop-kafka.ps1` ou exécute :
```powershell
.\stop-kafka.ps1
```

## Configuration du notification-service

Le `notification-service` est déjà configuré dans `application.yml` :
```yaml
spring:
  kafka:
    bootstrap-servers: localhost:9092
```

## Ordre de démarrage des services

1. **MySQL** (XAMPP/WAMP ou service Windows) sur port 3307
2. **Kafka** (via `start-kafka.ps1`)
3. **auth-service** (IntelliJ) - port 8080
4. **notification-service** (IntelliJ) - port 8085
5. **Frontend** (VS Code / IntelliJ) - port 4200

## Dépannage

### Erreur : "Port 9092 already in use"
```powershell
# Vérifier ce qui utilise le port
netstat -ano | findstr 9092
# Tuer le processus
Taskkill /PID <PID> /F
```

### Erreur : "Cannot find Java"
Assure-toi que JAVA_HOME est défini :
```powershell
[Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Java\jdk-17", "Machine")
```

### Réinitialiser Kafka (supprimer tous les messages)
```powershell
# Arrêter Kafka
.\stop-kafka.ps1
# Supprimer les logs
Remove-Item -Recurse -Force C:\kafka\kafka-logs
mkdir C:\kafka\kafka-logs
# Redémarrer
.\start-kafka.ps1
```

## Passage à Docker (déploiement)

Quand tu seras prêt à déployer, utilise le `docker-compose.yml` à la racine du projet.

Le `notification-service` détectera automatiquement l'environnement grâce aux variables d'environnement dans Docker.
