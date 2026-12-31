import asyncio
import os

import jwt
from fastapi import Request
from fastapi.responses import JSONResponse

ISSUER = os.getenv("KEYCLOAK_ISSUER_URI", "http://localhost:8180/realms/edetech")
JWKS = jwt.PyJWKClient(os.getenv("KEYCLOAK_JWKS_URI", f"{ISSUER}/protocol/openid-connect/certs"))
ALLOWED_ROLES = {"FORMATEUR"}


def _decode(token: str) -> dict:
    key = JWKS.get_signing_key_from_jwt(token).key
    return jwt.decode(
        token,
        key,
        algorithms=["RS256"],
        issuer=ISSUER,
        options={"require": ["exp", "iss"], "verify_aud": False},
    )


def _refuse(status: int, detail: str) -> JSONResponse:
    headers = {"WWW-Authenticate": "Bearer"} if status == 401 else None
    return JSONResponse({"detail": detail}, status_code=status, headers=headers)


async def protect_api(request: Request, call_next):
    if not request.url.path.startswith("/api/"):
        return await call_next(request)

    scheme, _, token = request.headers.get("authorization", "").partition(" ")
    if scheme.lower() != "bearer" or not token:
        return _refuse(401, "Token required")

    try:
        claims = await asyncio.to_thread(_decode, token)
    except jwt.PyJWKClientConnectionError:
        return _refuse(503, "Keycloak unavailable")
    except jwt.PyJWTError:
        return _refuse(401, "Invalid token")

    if claims.get("typ") != "Bearer":
        return _refuse(401, "Access token required")

    roles = set(claims.get("realm_access", {}).get("roles", []))
    if not roles & ALLOWED_ROLES:
        return _refuse(403, "Access denied")

    return await call_next(request)
