import logging
from contextlib import asynccontextmanager

import py_eureka_client.eureka_client as eureka_client
from fastapi import FastAPI, Request

from app import consumer, database
from app.config import settings
from app.routers import router

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("analysis")


@asynccontextmanager
async def lifespan(app: FastAPI):
    database.connect()
    await database.ping()

    rabbit = None
    try:
        rabbit = await consumer.start_consumer()
    except Exception as exc:  # le REST reste utilisable sans RabbitMQ
        logger.warning("RabbitMQ indisponible, consommateur non démarré : %s", exc)

    eureka_ok = False
    try:
        base_url = f"http://{settings.app_host}:{settings.app_port}"
        await eureka_client.init_async(
            eureka_server=settings.eureka_server,
            app_name=settings.app_name,
            # équivalent de eureka.instance.instance-id=${hostname}:${name}:${port}
            instance_id=f"{settings.app_host}:{settings.app_name}:{settings.app_port}",
            instance_host=settings.app_host,
            instance_port=settings.app_port,
            health_check_url=f"{base_url}/actuator/health",
            status_page_url=f"{base_url}/actuator/info",
            home_page_url=base_url,
        )
        eureka_ok = True
        logger.info("Enregistré dans Eureka sous %s", settings.app_name)
    except Exception as exc:  # le service reste utilisable sans Eureka
        logger.warning("Eureka indisponible, service non enregistré : %s", exc)

    yield

    if eureka_ok:
        await eureka_client.stop_async()
    if rabbit is not None:
        await rabbit.close()
    database.disconnect()


app = FastAPI(title="analysis-service", version="0.1.0", lifespan=lifespan)
app.include_router(router)


@app.get("/health", tags=["Health"])
async def health() -> dict:
    return {"status": "UP"}


# Mêmes routes que les services Spring Boot (Actuator)
@app.get("/actuator/health", include_in_schema=False)
async def actuator_health() -> dict:
    return {"status": "UP"}


@app.get("/actuator/info", include_in_schema=False)
async def actuator_info() -> dict:
    return {}


# Documentation lue par le Swagger de la Gateway (/analysis/v3/api-docs).
# La Gateway retire le préfixe /analysis et l'indique dans X-Forwarded-Prefix.
@app.get("/v3/api-docs", include_in_schema=False)
async def api_docs(request: Request) -> dict:
    schema = dict(app.openapi())
    prefix = request.headers.get("x-forwarded-prefix", "").rstrip("/")
    if prefix:
        schema["servers"] = [{"url": prefix}]
    return schema