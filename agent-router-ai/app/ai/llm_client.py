from dataclasses import dataclass, field
from typing import Optional

class LlmConfigError(RuntimeError):
    """Raised when the local model configuration cannot be used."""


@dataclass
class RawLlmSettings:
    llm_provider: str = "deepseek"
    llm_model: str = "deepseek-v4-flash"
    deepseek_api_key: str = ""
    deepseek_base_url: str = "https://api.deepseek.com"
    openai_api_key: str = ""
    openai_base_url: str = "https://api.openai.com/v1"
    dashscope_api_key: str = ""
    dashscope_base_url: str = ""


@dataclass
class ResolvedLlmConfig:
    provider: str
    model: str
    base_url: str
    sdk_type: str
    api_key_source: str
    config_source: str
    config_id: Optional[str] = None
    api_key: str = field(repr=False, default="")

    @property
    def api_key_empty(self) -> bool:
        return not bool((self.api_key or "").strip())

    @property
    def api_key_length(self) -> int:
        return len((self.api_key or "").strip())

    @property
    def api_key_masked(self) -> str:
        value = (self.api_key or "").strip()
        if not value:
            return ""
        if len(value) <= 8:
            return "****"
        return f"{value[:4]}****{value[-4:]}"

    @property
    def using_aliyun(self) -> bool:
        return "aliyun" in self.base_url.lower()

    @property
    def using_dashscope(self) -> bool:
        lowered = self.base_url.lower()
        return self.provider == "dashscope" or "dashscope" in lowered

    @property
    def using_deepseek(self) -> bool:
        return self.provider == "deepseek" and "api.deepseek.com" in self.base_url.lower()


def is_missing_api_key(api_key: Optional[str]) -> bool:
    value = (api_key or "").strip()
    if not value:
        return True
    lowered = value.lower()
    return lowered in {"your_api_key_here"} or "xxxx" in lowered or "placeholder" in lowered


def _strip(value: Optional[str]) -> str:
    return (value or "").strip()


def _normalise_provider(provider: str, raw: RawLlmSettings) -> str:
    value = _strip(provider).lower()
    if value:
        return value
    if _strip(raw.deepseek_api_key) or "deepseek" in _strip(raw.llm_model).lower():
        return "deepseek"
    if _strip(raw.dashscope_api_key) or "dashscope" in _strip(raw.dashscope_base_url).lower():
        return "dashscope"
    return "deepseek"


def resolve_llm_config(raw: RawLlmSettings) -> ResolvedLlmConfig:
    provider = _normalise_provider(raw.llm_provider, raw)
    model = _strip(raw.llm_model) or "deepseek-v4-flash"

    if provider == "deepseek":
        base_url = _strip(raw.deepseek_base_url) or "https://api.deepseek.com"
        if "dashscope" in base_url.lower() or "aliyun" in base_url.lower():
            raise LlmConfigError("DeepSeek base_url 配置错误，请检查是否为 https://api.deepseek.com")
        sdk_type = "anthropic-compatible" if base_url.rstrip("/").endswith("/anthropic") else "openai-compatible"
        return ResolvedLlmConfig(
            provider="deepseek",
            model=model,
            base_url=base_url.rstrip("/"),
            sdk_type=sdk_type,
            api_key=_strip(raw.deepseek_api_key),
            api_key_source="env:DEEPSEEK_API_KEY",
            config_source="env",
        )

    if provider == "openai":
        return ResolvedLlmConfig(
            provider="openai",
            model=model,
            base_url=(_strip(raw.openai_base_url) or "https://api.openai.com/v1").rstrip("/"),
            sdk_type="openai-compatible",
            api_key=_strip(raw.openai_api_key),
            api_key_source="env:OPENAI_API_KEY",
            config_source="env",
        )

    if provider == "dashscope":
        return ResolvedLlmConfig(
            provider="dashscope",
            model=model,
            base_url=(_strip(raw.dashscope_base_url) or "https://dashscope.aliyuncs.com/compatible-mode/v1").rstrip("/"),
            sdk_type="openai-compatible",
            api_key=_strip(raw.dashscope_api_key),
            api_key_source="env:DASHSCOPE_API_KEY",
            config_source="env",
        )

    raise LlmConfigError(f"不支持的模型 provider: {provider}")


def current_raw_settings() -> RawLlmSettings:
    from app.config import settings

    return RawLlmSettings(
        llm_provider=settings.llm_provider,
        llm_model=settings.llm_model,
        deepseek_api_key=settings.deepseek_api_key,
        deepseek_base_url=settings.deepseek_base_url,
        openai_api_key=settings.openai_api_key,
        openai_base_url=settings.openai_base_url,
        dashscope_api_key=settings.dashscope_api_key,
        dashscope_base_url=settings.dashscope_base_url,
    )


def ensure_api_key(config: Optional[ResolvedLlmConfig] = None) -> str:
    config = config or resolve_llm_config(current_raw_settings())

    if is_missing_api_key(config.api_key):
        raise LlmConfigError("API Key 未配置")
    return config.api_key


def log_model_diagnostics(config: ResolvedLlmConfig) -> None:
    print(
        "[llm-config] "
        f"final_provider={config.provider} "
        f"final_model={config.model} "
        f"final_base_url={config.base_url} "
        f"sdk_type={config.sdk_type} "
        f"api_key_source={config.api_key_source} "
        f"api_key_configured={str(not config.api_key_empty).lower()} "
        f"using_aliyun={str(config.using_aliyun).lower()} "
        f"using_dashscope={str(config.using_dashscope).lower()} "
        f"using_deepseek={str(config.using_deepseek).lower()} "
        f"config_source={config.config_source} "
        f"config_id={config.config_id}",
        flush=True,
    )


def create_chat_model(*, temperature: Optional[float] = None, max_tokens: Optional[int] = None):
    from app.config import settings
    from langchain_openai import ChatOpenAI

    config = resolve_llm_config(current_raw_settings())
    log_model_diagnostics(config)
    if config.provider == "deepseek" and config.sdk_type != "openai-compatible":
        raise LlmConfigError("DeepSeek base_url 配置错误，请检查是否为 https://api.deepseek.com")

    return ChatOpenAI(
        model=config.model,
        temperature=settings.llm_temperature if temperature is None else temperature,
        max_tokens=settings.llm_max_tokens if max_tokens is None else max_tokens,
        openai_api_key=ensure_api_key(config),
        openai_api_base=config.base_url,
    )


def public_llm_error_message(exc: Exception, config: Optional[ResolvedLlmConfig] = None) -> str:
    if isinstance(exc, LlmConfigError):
        return str(exc)

    message = str(exc).lower()
    if config and config.provider == "deepseek" and ("aliyun" in message or "dashscope" in message or "help.aliyun.com" in message):
        return "当前模型配置未生效，请检查后端 provider / base_url 配置。"
    if config and config.provider == "deepseek" and ("base_url" in message or "base url" in message or "not found" in message):
        return "DeepSeek base_url 配置错误，请检查是否为 https://api.deepseek.com"
    if (
        "invalid_api_key" in message
        or "incorrect api key" in message
        or "unauthorized" in message
        or "authentication" in message
        or "401" in message
    ):
        if config and config.provider == "deepseek":
            return "DeepSeek API Key 无效，请检查配置是否正确"
        return "API Key 无效"
    return "外部服务调用失败"
