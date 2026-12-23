# analysis-service (Python)

Service d'analyse de l'expression orale (FastAPI + MongoDB + RabbitMQ).
Port : 8087 — Swagger : http://localhost:8087/docs

## Lancer
```powershell
docker start mongo
docker compose up -d
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements-dev.txt
uvicorn app.main:app --port 8087 --reload
```

## Tests
```powershell
pytest
```
