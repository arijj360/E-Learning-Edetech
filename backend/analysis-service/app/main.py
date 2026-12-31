import logging
from contextlib import asynccontextmanager

import py_eureka_client.eureka_client as eureka_client

from fastapi import FastAPI, Request

from app import consumer, database
from app.config import settings
from app.routers import router
from app.management import router as management_router


logging.basicConfig(level=logging.INFO)

logger = logging.getLogger("analysis")


# =====================================================
# DEMARRAGE ET ARRET DU MICROSERVICE
# =====================================================

@asynccontextmanager
async def lifespan(app: FastAPI):

    # Connexion MongoDB
    database.connect()

    await database.ping()

    logger.info("Connexion MongoDB etablie")

    # Connexion RabbitMQ
    rabbit = None

    try:

        rabbit = await consumer.start_consumer()

        logger.info("Connexion RabbitMQ etablie")

    except Exception as exc:

        logger.warning(
            "RabbitMQ indisponible : %s",
            exc
        )

    # Enregistrement Eureka
    eureka_ok = False

    try:

        base_url = (
            f"http://{settings.app_host}:"
            f"{settings.app_port}"
        )

        await eureka_client.init_async(

            eureka_server=settings.eureka_server,

            app_name=settings.app_name,

            instance_id=(
                f"{settings.app_host}:"
                f"{settings.app_name}:"
                f"{settings.app_port}"
            ),

            instance_host=settings.app_host,

            instance_port=settings.app_port,

            health_check_url=(
                f"{base_url}/actuator/health"
            ),

            status_page_url=(
                f"{base_url}/actuator/info"
            ),

            home_page_url=base_url,
        )

        eureka_ok = True

        logger.info(
            "Enregistre dans Eureka sous %s",
            settings.app_name
        )

    except Exception as exc:

        logger.warning(
            "Eureka indisponible : %s",
            exc
        )

    try:

        yield

    finally:

        if eureka_ok:

            await eureka_client.stop_async()

        if rabbit is not None:

            await rabbit.close()

        database.disconnect()

        logger.info("Analysis-service arrete")


# =====================================================
# CONFIGURATION FASTAPI
# =====================================================

app = FastAPI(

    title="Analysis Service",

    description=(
        "Microservice d'analyse des performances "
        "orales avec Gemini AI, MongoDB et RabbitMQ."
    ),

    version="1.0.0",

    lifespan=lifespan
)


# =====================================================
# ENREGISTREMENT DES ROUTES
# =====================================================

app.include_router(router)

app.include_router(management_router)


# =====================================================
# HEALTH CHECK
# =====================================================

@app.get(
    "/health",
    tags=["Health"],
    summary="Verifier la disponibilite du service"
)
async def health() -> dict:

    return {
        "status": "UP"
    }


@app.get(
    "/actuator/health",
    include_in_schema=False
)
async def actuator_health() -> dict:

    return {
        "status": "UP"
    }


@app.get(
    "/actuator/info",
    include_in_schema=False
)
async def actuator_info() -> dict:

    return {
        "service": "analysis-service",
        "version": "1.0.0"
    }


# =====================================================
# DOCUMENTATION SWAGGER VIA API GATEWAY
# =====================================================

@app.get(
    "/v3/api-docs",
    include_in_schema=False
)
async def api_docs(request: Request) -> dict:

    schema = dict(app.openapi())

    schema["servers"] = [
        {
            "url": "/analysis",
            "description": "API Gateway"
        }
    ]

    return schema

from app.security import protect_api
app.middleware("http")(protect_api)


from fastapi import Response
from prometheus_client import CONTENT_TYPE_LATEST, generate_latest


@app.get("/actuator/prometheus", include_in_schema=False)
def prometheus_metrics():
    return Response(generate_latest(), media_type=CONTENT_TYPE_LATEST)
