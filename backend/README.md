# Lancer la plateforme avec Docker

```powershell
cd E-Learning-Edetech/backend
powershell -ExecutionPolicy Bypass -File record-service/scripts/download-models.ps1   # une seule fois
docker compose up -d --build --wait
```

Si d'anciens conteneurs `edetech-keycloak` ou `edetech-rabbitmq` tournent encore, arrêtez-les d'abord
(mêmes ports) : `docker stop edetech-keycloak edetech-rabbitmq`.

| Adresse | Contenu |
|---|---|
| http://localhost:8089/swagger-ui.html | Swagger de tous les services, via la gateway |
| http://localhost:8761 | Eureka |
| http://localhost:8180/admin | Keycloak (`admin` / `admin`), comptes de test : `keycloak/README.md` |
| http://localhost:3000 | Grafana (`admin` / `admin`), tableau de bord « Edetech - Microservices » |
| http://localhost:9090/targets | Prometheus |
| http://localhost:15672 | RabbitMQ (`guest` / `guest`) |

`record-service` (PostgreSQL) et `analysis-service` (MongoDB) n'ont pas de port publié :
on y accède seulement par la gateway, avec un jeton.

```powershell
docker compose logs -f record-service                                          # logs
docker compose exec record-db psql -U record -d recordingdb -c "select id, status from recordings"
docker compose down                                                            # arrêter, données conservées
docker compose down -v                                                         # tout effacer
```

## CI/CD

`.github/workflows/ci.yml` : à chaque push, tests et image Docker de chaque service.
Sur `main`, les images sont aussi publiées sur GitHub Packages.
