from contextlib import asynccontextmanager

from fastapi import FastAPI

from app import database
from app.routers import router


@asynccontextmanager
async def lifespan(app: FastAPI):
    database.connect()
    await database.ping()
    yield
    database.disconnect()


app = FastAPI(title="analysis-service", version="0.1.0", lifespan=lifespan)
app.include_router(router)


@app.get("/health", tags=["Health"])
async def health() -> dict:
    return {"status": "UP"}
