# 🎙️ Recording Service — E-Learning Edetech

Microservice **Spring Boot 3.5 / Java 17** chargé de la réception, du stockage et de la transcription asynchrone des enregistrements audio de la plateforme d'expression orale Edetech.

---

## 🏗️ Architecture

```
RecordingController
   └─► RecordingServiceImpl          contrôles : format, taille, durée, doublon, tentatives, verrou
          ├─► RecordingLifecycleService   seul endroit où le statut change (+ historique)
          └─► TranscriptionAsyncService   en arrière-plan
                 ├─► VoskSpeechToTextClient
                 └─► TranscribedEventDispatcher ─► RabbitMQ ─► analysis-service
```

### Cycle de vie d'un enregistrement

```
UPLOADED ─► VALIDATED ─► PROCESSING ─► TRANSCRIBED ─► ANALYZED
                             │   ▲
                             ▼   │ retry
                            FAILED
```

Toute autre transition est refusée (409). Un fichier refusé au contrôle n'est pas conservé.

### Règles par mode (modifiables dans `application.yml`, `recording.rules`)

| Mode | Durée | Tentatives | Verrouillé |
|------|-------|------------|------------|
| `TRAINING` | 1 à 300 s | illimitées | non |
| `SIMULATION` | 5 à 180 s | illimitées | non |
| `EXAM` | 30 à 120 s | 2 par utilisateur et par `sessionId` | oui |

---

## 🚀 Lancer le service

Toute la plateforme avec Docker (PostgreSQL, monitoring) : voir `backend/README.md`.
Pour lancer seulement ce service depuis Maven, avec H2 en mémoire :

```powershell
cd E-Learning-Edetech/backend/record-service
powershell -ExecutionPolicy Bypass -File scripts/download-models.ps1   # une seule fois
docker compose up -d                                                  # RabbitMQ
docker compose -f ../keycloak/docker-compose.yml up -d                # Keycloak
./mvnw.cmd spring-boot:run
```

Le service écoute sur **`http://localhost:8037`**.

| URL | Description |
|-----|-------------|
| `http://localhost:8037/swagger-ui/index.html` | Documentation interactive (Swagger UI) |
| `http://localhost:8037/h2-console` | Console H2, seulement avec `H2_CONSOLE_ENABLED=true` (accès à la base sans token) |
| `http://localhost:8037/actuator/health` | Health check |
| `http://localhost:15672` | Interface RabbitMQ (guest / guest) |

---

## 📡 API REST

| Méthode | URL | Description | Code succès |
|---------|-----|-------------|-------------|
| `POST` | `/api/recordings` | Soumettre un enregistrement audio | `201 Created` |
| `GET` | `/api/recordings/{id}` | Métadonnées d'un enregistrement | `200 OK` |
| `GET` | `/api/recordings/{id}/transcript` | Transcription (409 si pas prête) | `200 OK` |
| `GET` | `/api/recordings` | Liste paginée (page, size, sort) | `200 OK` |
| `GET` | `/api/recordings/rules` | Règles de chaque mode | `200 OK` |
| `GET` | `/api/recordings/{id}/history` | Historique des statuts | `200 OK` |
| `POST` | `/api/recordings/{id}/retry` | Relancer une transcription `FAILED` | `202 Accepted` |
| `POST` | `/api/recordings/{id}/analyzed` | Fin d'analyse, appelé par analysis-service | `200 OK` |
| `PATCH` | `/api/recordings/{id}` | Modifier `fileName` et/ou `language` (JSON) | `200 OK` |
| `DELETE` | `/api/recordings/{id}` | Suppression RGPD | `204 No Content` |

### Sécurité (Keycloak)

Chaque appel doit envoyer `Authorization: Bearer <access_token>`. Comptes de test et obtention
d'un token : `backend/keycloak/README.md`. Dans Swagger, le bouton **Authorize** demande directement `username` et `password` (`client_secret` reste vide) ; se reconnecter à l'expiration du token (15 min).

| Rôle | Accès |
|------|-------|
| `APPRENANT` | Dépose, lit, modifie, relance et supprime **ses** enregistrements |
| `FORMATEUR` | Lecture seule de tous les enregistrements (`?userId=` obligatoire pour la liste) |
| `ETABLISSEMENT` | Seulement `/rules` |
| `SERVICE` | Seulement `/{id}/analyzed` (compte de service d'analysis-service) |

Le propriétaire est lu dans le claim `user_id` du token : le `POST` n'a plus de paramètre `userId`.
Sans token valide : `401`. Rôle insuffisant ou enregistrement d'un autre : `403`.
Swagger, `/actuator/health` et `/actuator/info` restent publics.

### Formats audio acceptés
`.wav` · `.mp3` · `.ogg` — maximum **10 Mo** (OGG : codec Vorbis seulement, pas Opus)

### Langues supportées
`FR` (Français) · `EN` (Anglais)

---

## ⚙️ Configuration

| Propriété | Valeur par défaut | Description |
|-----------|-------------------|-------------|
| `server.port` | `8037` | Port HTTP |
| `recording.storage.path` | `./data/recordings` | Répertoire de stockage des fichiers audio |
| `recording.transcription.stub-delay-ms` | `2000` | Délai simulé (ms) du stub STT |
| `TRANSCRIPTION_ENGINE` | `vosk` | `vosk` ou `stub` (texte fictif) |
| `VOSK_MODELS_PATH` | `./models` | Dossier des modèles Vosk |
| `EVENTS_PUBLISHER` | `rabbit` | `rabbit` ou `log` (sans broker) |
| `RABBITMQ_HOST`, `RABBITMQ_PORT` | `localhost`, `5672` | Adresse de RabbitMQ |
| `EUREKA_SERVER_URL` | `http://localhost:8761/eureka/` | URL du serveur Eureka |
| `EUREKA_REGISTER`, `EUREKA_FETCH` | `true` | Activer l'inscription Eureka |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8180/realms/oral-platform` | Issuer des JWT acceptés |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | H2 en mémoire | Base de données (PostgreSQL dans Docker) |
| `H2_CONSOLE_ENABLED` | `false` | Activer la console H2 |
| `RECORDING_STORAGE_PATH` | `./data/recordings` | Variable d'environnement pour le chemin de stockage |

---

## 🧪 Tests

```powershell
./mvnw.cmd test
```

La suite couvre les règles unitaires, la couche HTTP et les scénarios complets
(`RecordingFlowTest`). Elle n'a besoin ni de Vosk ni de RabbitMQ.

Le dossier `samples/` contient des audios parlés (voix de synthèse) pour essayer l'API dans Swagger.

---

## 🔌 Événement RecordingTranscribed

Exchange `edetech.events` (topic), clé `recording.transcribed`, file durable `analysis.recording-transcribed`.

```json
{ "recordingId": 1, "userId": 42, "transcriptId": 1, "sessionId": null, "mode": "TRAINING",
  "language": "FR", "durationSeconds": 5, "text": "bonjour ...", "confidence": 0.97,
  "timestamp": "2026-12-18T16:50:17" }
```

Si RabbitMQ est arrêté, l'événement est renvoyé toutes les 15 s. Il peut arriver deux fois :
le consommateur doit ignorer un `recordingId` déjà traité.

Côté analysis-service (avec `spring-boot-starter-amqp` et un bean `Jackson2JsonMessageConverter`) :

```java
@RabbitListener(queues = "analysis.recording-transcribed")
void onTranscribed(RecordingTranscribedEvent event) {
    // analyser event.text(), puis appeler POST /api/recordings/{recordingId}/analyzed
}
```

---

## 🔌 Événement reçu : FeedbackValidated

Publié par feedback-service quand un formateur valide ou ajuste un feedback.
Exchange `oral-platform.events` (topic), clé `feedback.validated`, file durable `record.feedback-validated`.

```json
{ "feedbackId": 3, "recordingId": 1, "userId": 42, "status": "VALIDATED", "averageScore": 14.5 }
```

`feedbackStatus` (`VALIDATED` ou `ADJUSTED`) apparaît alors dans `GET /api/recordings/{id}`.
Le message est ignoré si le statut est `AUTO_GENERATED`, si l'enregistrement n'existe pas
ou si `userId` n'est pas son propriétaire. Un message en erreur est abandonné après 5 essais.

---

## 📦 Choix techniques

| Sujet | Choix | Justification |
|-------|-------|---------------|
| Java | 17 (LTS) | Requis par Spring Boot 3.x |
| Build | Maven | Cohérence avec le reste du projet |
| BDD | PostgreSQL (Docker), H2 (dev, tests) | Données conservées ; tests rapides sans installation |
| Lombok | ✅ | Réduit le boilerplate des entités |
| Actuator | ✅ | Health check Docker, métriques Prometheus (dont `recording_transcription_seconds`) |
| Pool asynchrone | 2 core / 4 max / queue 50 | Équilibre charge / ressources |
