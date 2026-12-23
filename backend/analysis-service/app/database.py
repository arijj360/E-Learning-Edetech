from motor.motor_asyncio import AsyncIOMotorClient, AsyncIOMotorDatabase

from app.config import settings

client: AsyncIOMotorClient | None = None


def connect() -> None:
    global client
    client = AsyncIOMotorClient(settings.mongo_uri)


async def ping() -> None:
    await client.admin.command("ping")


def disconnect() -> None:
    if client is not None:
        client.close()


def get_db() -> AsyncIOMotorDatabase:
    return client[settings.mongo_db]
