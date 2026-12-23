import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI

from app import consumer, database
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

    yield

    if rabbit is not None:
        await rabbit.close()
    database.disconnect()


app = FastAPI(title="analysis-service", version="0.1.0", lifespan=lifespan)
app.include_router(router)


@app.get("/health", tags=["Health"])
async def health() -> dict:
    return {"status": "UP"}