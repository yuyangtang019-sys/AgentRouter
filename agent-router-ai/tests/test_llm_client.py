import unittest

from app.ai.llm_client import (
    RawLlmSettings,
    is_missing_api_key,
    public_llm_error_message,
    resolve_llm_config,
)


class LlmClientTest(unittest.TestCase):
    def test_detects_missing_or_placeholder_api_key(self):
        self.assertTrue(is_missing_api_key(""))
        self.assertTrue(is_missing_api_key("   "))
        self.assertTrue(is_missing_api_key("your_api_key_here"))
        self.assertTrue(is_missing_api_key("your_api_key_here"))
        self.assertFalse(is_missing_api_key("valid_test_key"))

    def test_maps_authentication_errors_to_chinese_message(self):
        exc = RuntimeError("Error code: 401 - invalid_api_key Incorrect API key provided")
        config = resolve_llm_config(RawLlmSettings(
            llm_provider="deepseek",
            deepseek_api_key="valid_test_key",
            deepseek_base_url="https://api.deepseek.com",
            llm_model="deepseek-v4-flash",
        ))
        self.assertEqual(public_llm_error_message(exc, config), "DeepSeek API Key 无效，请检查配置是否正确")

    def test_maps_other_errors_to_chinese_message(self):
        exc = RuntimeError("connection reset")
        self.assertEqual(public_llm_error_message(exc), "外部服务调用失败")

    def test_resolves_deepseek_openai_compatible_config(self):
        config = resolve_llm_config(RawLlmSettings(
            llm_provider="deepseek",
            deepseek_api_key="valid_test_key",
            deepseek_base_url="https://api.deepseek.com",
            llm_model="deepseek-v4-flash",
        ))

        self.assertEqual(config.provider, "deepseek")
        self.assertEqual(config.model, "deepseek-v4-flash")
        self.assertEqual(config.base_url, "https://api.deepseek.com")
        self.assertEqual(config.sdk_type, "openai-compatible")
        self.assertEqual(config.api_key_source, "env:DEEPSEEK_API_KEY")
        self.assertFalse(config.using_aliyun)
        self.assertFalse(config.using_dashscope)
        self.assertTrue(config.using_deepseek)

    def test_deepseek_ignores_legacy_dashscope_base_url(self):
        config = resolve_llm_config(RawLlmSettings(
            llm_provider="deepseek",
            deepseek_api_key="valid_test_key",
            deepseek_base_url="",
            dashscope_api_key="legacy_test_key",
            dashscope_base_url="https://dashscope.aliyuncs.com/compatible-mode/v1",
            llm_model="deepseek-v4-flash",
        ))

        self.assertEqual(config.provider, "deepseek")
        self.assertEqual(config.base_url, "https://api.deepseek.com")
        self.assertFalse(config.using_aliyun)
        self.assertFalse(config.using_dashscope)


if __name__ == "__main__":
    unittest.main()
