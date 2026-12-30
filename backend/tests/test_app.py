import os
import unittest
from unittest.mock import patch

from fastapi import HTTPException
from fastapi.testclient import TestClient
import app


class OpenAIModelSelectionTests(unittest.TestCase):
    def test_uses_requested_model(self):
        with patch.object(app, "OPENAI_MODEL", ""):
            self.assertEqual(app.select_openai_model("gpt-test-model"), "gpt-test-model")

    def test_uses_configured_default(self):
        with patch.object(app, "OPENAI_MODEL", "configured-model"):
            self.assertEqual(app.select_openai_model(None), "configured-model")

    def test_fails_clearly_when_no_model_is_configured(self):
        with patch.object(app, "OPENAI_MODEL", ""):
            with self.assertRaises(HTTPException) as raised:
                app.select_openai_model(None)
            self.assertEqual(raised.exception.status_code, 503)


class BackendSecurityTests(unittest.TestCase):
    def setUp(self):
        self.client = TestClient(app.app)
        app._RATE_LIMITS.clear()

    def test_chat_rejects_missing_token(self):
        with patch.dict(os.environ, {"MINECRAFT_AI_BACKEND_TOKEN": "test-secret"}):
            response = self.client.post("/chat", json={"message": "hello"})
        self.assertEqual(response.status_code, 401)

    def test_models_rejects_wrong_token(self):
        with patch.dict(os.environ, {"MINECRAFT_AI_BACKEND_TOKEN": "test-secret"}):
            response = self.client.get(
                "/models",
                headers={"Authorization": "Bearer wrong-secret"},
            )
        self.assertEqual(response.status_code, 401)

    def test_protected_route_fails_closed_when_server_token_is_missing(self):
        with patch.dict(os.environ, {"MINECRAFT_AI_BACKEND_TOKEN": ""}):
            response = self.client.get("/models")
        self.assertEqual(response.status_code, 503)

    def test_correct_token_passes_authentication(self):
        env = {
            "MINECRAFT_AI_BACKEND_TOKEN": "test-secret",
            "OPENAI_API_KEY": "",
        }
        with patch.dict(os.environ, env):
            response = self.client.get(
                "/models",
                headers={"Authorization": "Bearer test-secret"},
            )
        # 503 is the expected provider configuration response; 401 would mean auth failed.
        self.assertEqual(response.status_code, 503)
        self.assertIn("OPENAI_API_KEY", response.json()["detail"])

    def test_protected_routes_are_rate_limited(self):
        with patch.object(app, "_RATE_LIMIT", 1):
            first = self.client.get("/models")
            second = self.client.get("/models")
        self.assertEqual(first.status_code, 503)
        self.assertEqual(second.status_code, 429)
        self.assertIn("Retry-After", second.headers)


if __name__ == "__main__":
    unittest.main()
