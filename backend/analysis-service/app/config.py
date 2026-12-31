from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    mongo_uri: str = "mongodb://localhost:27017"
    mongo_db: str = "analysis_db"
    rabbitmq_url: str = "amqp://guest:guest@localhost:5672/"
    rabbitmq_exchange: str = "edetech.events"
    rabbitmq_queue: str = "analysis.simulation-finished"
    rabbitmq_routing_key: str = "simulation.finished"
    rabbitmq_completed_key: str = "analysis.completed"

    record_url: str = "http://localhost:8037"
    exam_content_url: str = "http://localhost:8082"

    gemini_api_key: str = ""
    gemini_model: str = "gemini-3.8-flash"

    eureka_server: str = "http://localhost:8761/eureka/"
    app_name: str = "analysis-service"
    app_host: str = "localhost"
    app_port: int = 8087

    model_config = SettingsConfigDict(env_file=".env")


settings = Settings()