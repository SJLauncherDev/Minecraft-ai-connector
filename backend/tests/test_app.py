import unittest
from unittest.mock import patch

from fastapi import HTTPException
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


if __name__ == "__main__":
    unittest.main()
