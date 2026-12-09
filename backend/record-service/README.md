# 🎙️ Recording Service — E-Learning Edetech

Microservice **Spring Boot 3.5 / Java 17** chargé de la réception, du stockage et de la transcription asynchrone des enregistrements audio de la plateforme d'expression orale Edetech.

---

## 🏗️ Architecture

```
┌──────────────────────────────────────────────────────────────┐
│                       RecordingController                     │
│           POST  GET  GET/transcript  GET(list)  DELETE        │
└────────────────────────┬─────────────────────────────────────┘
                         │ RecordingService (interface)
                         ▼
              ┌──────────────────────┐
              │  RecordingServiceImpl │  ──► RecordingRepository (H2)
              └──────────┬───────────┘
                         │ délègue
                         ▼
           ┌───────────────────────────┐
           │  TranscriptionAsyncService │  ──► SpeechToTextClient (stub)
           └───────────────────────────┘       └─► RecordingEventPublisher (log)
```

### Cycle de vie d'un enregistrement

```
UPLOADED ──► PROCESSING ──► TRANSCRIBED
                   │
                   └──► FAILED
```

---

## 🚀 Lancer le service

```powershell
cd E-Learning-Edetech/backend/record-service
./mvnw.cmd spring-boot:run
```

Le service écoute sur **`http://localhost:8037`**.

| URL | Description |
|-----|-------------|
| `http://localhost:8037/swagger-ui/index.html` | Documentation interactive (Swagger UI) |
| `http://localhost:8037/h2-console` | Console H2 (dev uniquement) |
| `http://localhost:8037/actuator/health` | Health check |

---

## 📡 API REST

| Méthode | URL | Description | Code succès |
|---------|-----|-------------|-------------|
| `POST` | `/api/recordings` | Soumettre un enregistrement audio | `201 Created` |
| `GET` | `/api/recordings/{id}` | Métadonnées d'un enregistrement | `200 OK` |
| `GET` | `/api/recordings/{id}/transcript` | Transcription (409 si pas prête) | `200 OK` |
| `GET` | `/api/recordings?userId=42` | Liste paginée (page, size, sort) | `200 OK` |
| `DELETE` | `/api/recordings/{id}` | Suppression RGPD | `204 No Content` |

### Formats audio acceptés
`.wav` · `.mp3` · `.ogg` — maximum **10 Mo**

### Langues supportées
`FR` (Français) · `EN` (Anglais)

---

## ⚙️ Configuration

| Propriété | Valeur par défaut | Description |
|-----------|-------------------|-------------|
| `server.port` | `8037` | Port HTTP |
| `recording.storage.path` | `./data/recordings` | Répertoire de stockage des fichiers audio |
| `recording.transcription.stub-delay-ms` | `2000` | Délai simulé (ms) du stub STT |
| `EUREKA_SERVER_URL` | `http://localhost:8761/eureka/` | URL du serveur Eureka |
| `EUREKA_REGISTER` | `false` | Activer l'inscription Eureka |
| `RECORDING_STORAGE_PATH` | `./data/recordings` | Variable d'environnement pour le chemin de stockage |

---

## 🧪 Tests

```powershell
./mvnw.cmd test
```

La suite de tests comprend :
- **`RecordingServiceImplTest`** — 12 tests unitaires (upload, get, transcript, list, delete)
- **`RecordingControllerTest`** — 10 tests Web MVC (codes HTTP, body JSON, erreurs)
- **`StubSpeechToTextClientTest`** — 3 tests unitaires du client STT stub

---

## 🔌 Intégrations stubées (à remplacer en production)

| Interface | Stub actuel | Remplacement prévu |
|-----------|-------------|-------------------|
| `SpeechToTextClient` | `StubSpeechToTextClient` (délai simulé + texte fictif) | Whisper / Vosk via `RestClient` |
| `RecordingEventPublisher` | `LoggingRecordingEventPublisher` (log SLF4J) | RabbitMQ / Kafka |

---

## 🚫 Hors périmètre (session actuelle)

- ❌ Authentification Keycloak/JWT (session 8)
- ❌ Broker de messages réel (session 7)
- ❌ Conteneurisation Docker (session 9)
- ❌ Appels synchrones vers d'autres microservices

---

## 📦 Choix techniques

| Sujet | Choix | Justification |
|-------|-------|---------------|
| Java | 17 (LTS) | Requis par Spring Boot 3.x |
| Build | Maven | Cohérence avec le reste du projet |
| BDD | H2 en mémoire | Dev/test rapide, zéro configuration |
| Lombok | ✅ | Réduit le boilerplate des entités |
| Actuator | ✅ | Health check pour le futur Docker Compose |
| Pool asynchrone | 2 core / 4 max / queue 50 | Équilibre charge / ressources |
