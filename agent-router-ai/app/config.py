from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")

    # LLM
    llm_provider: str = "deepseek"
    deepseek_api_key: str = ""
    deepseek_base_url: str = "https://api.deepseek.com"
    openai_api_key: str = ""
    openai_base_url: str = "https://api.openai.com/v1"
    dashscope_api_key: str = ""
    dashscope_base_url: str = ""
    llm_model: str = "deepseek-v4-flash"
    llm_temperature: float = 0.3
    llm_max_tokens: int = 1000

    # MySQL
    db_host: str = "localhost"
    db_port: int = 3306
    db_name: str = "agent_router"
    db_user: str = "agent_router"
    db_password: str = ""

    # MinIO
    minio_endpoint: str = "localhost:9000"  # host:port, no protocol prefix
    minio_access_key: str = ""
    minio_secret_key: str = ""
    minio_bucket: str = "agent-router"
    minio_secure: bool = False

    # Service
    app_port: int = 8022


settings = Settings()
