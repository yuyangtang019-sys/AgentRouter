import io
import unittest
from contextlib import redirect_stdout

from app.ai.llm_client import ResolvedLlmConfig, log_model_diagnostics


class LlmLoggingSecurityTest(unittest.TestCase):
    def test_diagnostics_never_include_api_key_value_mask_or_length(self):
        config = ResolvedLlmConfig(
            provider="deepseek",
            model="deepseek-chat",
            base_url="https://api.deepseek.com",
            sdk_type="openai-compatible",
            api_key_source="env:DEEPSEEK_API_KEY",
            config_source="env",
            api_key="sensitive_marker_value",
        )

        output = io.StringIO()
        with redirect_stdout(output):
            log_model_diagnostics(config)

        log_line = output.getvalue()
        self.assertNotIn("sensitive_marker_value", log_line)
        self.assertNotIn("api_key_masked", log_line)
        self.assertNotIn("api_key_length", log_line)
        self.assertIn("api_key_configured=true", log_line)


if __name__ == "__main__":
    unittest.main()
