from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    mongo_uri: str = "mongodb://localhost:27017"
    mongo_db: str = "analysis_db"
    rabbitmq_url: str = "amqp://guest:guest@localhost:5672/"
    rabbitmq_exchange: str = "exam.events"
    rabbitmq_queue: str = "analysis.simulation-finished"
    rabbitmq_routing_key: str = "simulation.finished"

    eureka_server: str = "http://localhost:8761/eureka/"
    app_name: str = "analysis-service"
    app_host: str = "localhost"
    app_port: int = 8087

    model_config = SettingsConfigDict(env_file=".env")


settings = Settings()
