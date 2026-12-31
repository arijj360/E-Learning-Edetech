"""Dedicated Keycloak client for internal calls. Never set headers on the Gemini client."""
import asyncio
import os
import re
import time
from urllib.parse import urlsplit

import httpx

_lock = asyncio.Lock()
_token = ""
_until = 0.0


def _origin(key, default):
    value = os.getenv(key, default).rstrip("/")
    url = urlsplit(value)
    if (not url.hostname or url.username is not None or url.path or url.query or url.fragment
            or not (url.scheme == "https" or
                    (url.scheme == "http" and url.hostname in {"localhost", "127.0.0.1", "gateway", "keycloak"}))):
        raise RuntimeError(f"Invalid trusted origin in {key}")
    return value


async def _bearer(rejected=None):
    global _token, _until
    async with _lock:
        if _token and time.monotonic() < _until and _token != rejected:
            return _token
        secret = os.getenv("ANALYSIS_CLIENT_SECRET")
        if not secret:
            raise RuntimeError("ANALYSIS_CLIENT_SECRET is missing")
        origin = _origin("EDETECH_AUTH_ORIGIN", "http://localhost:8180")
        async with httpx.AsyncClient(timeout=8, trust_env=False, follow_redirects=False) as auth:
            result = await auth.post(
                origin + "/realms/edetech/protocol/openid-connect/token",
                auth=("analysis-service", secret),
                data={"grant_type": "client_credentials"},
            )
        if result.status_code != 200:
            raise RuntimeError(f"Service login failed (HTTP {result.status_code})")
        data = result.json()
        token = data.get("access_token")
        if not token or data.get("token_type", "").lower() != "bearer":
            raise RuntimeError("Keycloak did not return a bearer token")
        _until = time.monotonic() + max(0, int(data.get("expires_in", 0)) - 30)
        _token = token
        return token


async def internal(method, path, *, params=None):
    if not ((method == "GET" and re.fullmatch(
            r"/(?:record/api/recordings/[0-9]+(?:/audio|/transcript)?|exam-content/api/(?:grids/[BC][12]|topics/[0-9]+))", path))
            or (method == "POST" and re.fullmatch(r"/record/api/recordings/[0-9]+/analyzed", path))):
        raise ValueError("Unexpected service operation")
    origin = _origin("EDETECH_GATEWAY_ORIGIN", "http://localhost:8089")
    token = await _bearer()
    async with httpx.AsyncClient(timeout=45, trust_env=False, follow_redirects=False) as client:
        for attempt in range(2):
            result = await client.request(method, origin + path, params=params,
                                          headers={"Authorization": "Bearer " + token})
            if result.status_code != 401 or attempt:
                break
            token = await _bearer(token)
    if result.status_code in (401, 403):
        raise RuntimeError(f"Internal {method} {path} denied (HTTP {result.status_code})")
    return result
