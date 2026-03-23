import logging

from fastapi import Depends, HTTPException, status
from fastapi.security import APIKeyHeader

from app.config import settings

logger = logging.getLogger(__name__)
api_key_header = APIKeyHeader(name="X-API-Key", auto_error=False)


async def verify_api_key(incoming_api_key: str | None = Depends(api_key_header)) -> str:
    if not settings.api_key:
        logger.warning("API_KEY is empty; endpoint security is bypassed.")
        return "no-key-configured"

    if incoming_api_key != settings.api_key:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or missing API key",
        )

    return incoming_api_key
