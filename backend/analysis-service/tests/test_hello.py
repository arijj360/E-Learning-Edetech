import httpx

from app.main import app


async def test_hello():
    # ASGITransport ne lance pas le lifespan : pas besoin de MongoDB
    transport = httpx.ASGITransport(app=app)
    async with httpx.AsyncClient(transport=transport, base_url="http://test") as client:
        response = await client.get("/api/analyses/hello")
    assert response.status_code == 200
    assert "running" in response.json()["message"]


async def test_health():
    transport = httpx.ASGITransport(app=app)
    async with httpx.AsyncClient(transport=transport, base_url="http://test") as client:
        response = await client.get("/health")
    assert response.json() == {"status": "UP"}
