from pathlib import Path

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")

    app_name: str = "AI Recognition Services"
    app_host: str = "0.0.0.0"
    app_port: int = 8000
    log_level: str = "INFO"

    api_key: str = Field(default="", description="Shared API key between backend and AI services")

    face_model_name: str = "buffalo_l"
    face_model_root: str = "./models/insightface"
    face_det_width: int = 640
    face_det_height: int = 640
    face_match_threshold: float = 0.45
    face_provider: str = "cpu"

    embeddings_dir: str = "./data/employee_embeddings"

    yolo_model_path: str = "yolov8n.pt"
    yolo_conf_threshold: float = 0.3

    @property
    def embeddings_path(self) -> Path:
        return Path(self.embeddings_dir)


settings = Settings()
