import os
import unittest
from unittest.mock import patch

import httpx
from app import service_auth as auth


class InternalTests(unittest.IsolatedAsyncioTestCase):
    async def test_restrict_and_refresh(self):
        calls = []
        tokens = iter(["first", "second"])

        def reply(req):
            calls.append(req.url.path)
            if req.url.port == 8180:
                self.assertEqual(req.url.host, "localhost")
                self.assertTrue(req.headers["Authorization"].startswith("Basic "))
                return httpx.Response(200, json={"token_type": "Bearer",
                    "expires_in": 300, "access_token": next(tokens)})
            self.assertEqual(req.url.port, 8089)
            if req.headers["Authorization"] == "Bearer first":
                return httpx.Response(401)
            self.assertEqual(req.headers["Authorization"], "Bearer second")
            return httpx.Response(200)

        original = httpx.AsyncClient
        def client(**kwargs):
            return original(transport=httpx.MockTransport(reply), **kwargs)

        with patch.dict(os.environ, {"ANALYSIS_CLIENT_SECRET": "fixture"}, clear=True), \
                patch.object(auth, "_token", ""), patch.object(auth, "_until", 0), \
                patch.object(httpx, "AsyncClient", client):
            for path in ("https://example.invalid", "/record/api/recordings/1/../2",
                         "/record/api/recordings/2/history", "/record/api/recordings", "/exam-content/api/grids",
                         "/exam-content/api/topics/random", "/exam-content/api/criteria"):
                with self.assertRaises(ValueError):
                    await auth.internal("GET", path)
            self.assertEqual(calls, [])
            self.assertEqual((await auth.internal("GET", "/record/api/recordings/1/audio")).status_code, 200)
            await auth.internal("POST", "/record/api/recordings/1/analyzed")
            await auth.internal("GET", "/exam-content/api/grids/B2", params={"lang": "EN"})
            await auth.internal("GET", "/exam-content/api/topics/23")
            self.assertEqual(len(calls), 7)
