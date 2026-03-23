from __future__ import annotations

import base64
import logging
from datetime import UTC, datetime

import cv2
import numpy as np
from fastapi import Body, Depends, FastAPI, File, HTTPException, Request, UploadFile

from app.config import settings
from app.schemas import (
    ClothesDetectionResponse,
    ColorCount,
    FaceDetectionResult,
    FaceRecognitionResponse,
    FaceRegisterResponse,
    ImagePayload,
)
from app.security import verify_api_key
from app.services.clothes_service import ClothesDetectionService
from app.services.face_service import FaceRecognitionService

logging.basicConfig(
    level=getattr(logging, settings.log_level.upper(), logging.INFO),
    format="%(asctime)s | %(levelname)s | %(name)s | %(message)s",
)
logger = logging.getLogger(__name__)

app = FastAPI(title=settings.app_name)
app.state.face_service = FaceRecognitionService()
app.state.clothes_service = ClothesDetectionService()


def _iso_now() -> str:
    return datetime.now(UTC).isoformat()


async def _read_image(file: UploadFile) -> np.ndarray:
    contents = await file.read()
    if not contents:
        raise HTTPException(status_code=400, detail="Uploaded file is empty")

    np_image = np.frombuffer(contents, np.uint8)
    image = cv2.imdecode(np_image, cv2.IMREAD_COLOR)
    if image is None:
        raise HTTPException(status_code=400, detail="Invalid image file")

    return image


def _decode_base64_image(image_base64: str) -> np.ndarray:
    try:
        if "," in image_base64:
            image_base64 = image_base64.split(",", 1)[1]
        raw = base64.b64decode(image_base64)
    except Exception as exc:
        raise HTTPException(status_code=400, detail=f"Invalid base64 image payload: {exc}") from exc

    np_image = np.frombuffer(raw, np.uint8)
    image = cv2.imdecode(np_image, cv2.IMREAD_COLOR)
    if image is None:
        raise HTTPException(status_code=400, detail="Could not decode base64 image")

    return image


async def _resolve_image(
    file: UploadFile | None,
    payload: ImagePayload | None,
) -> tuple[np.ndarray, str | None, str | None]:
    if file is not None:
        image = await _read_image(file)
        return image, None, None

    if payload is None:
        raise HTTPException(status_code=400, detail="Either multipart file or JSON imageBase64 is required")

    image = _decode_base64_image(payload.imageBase64)
    return image, payload.cameraId, payload.timestamp


async def _hydrate_payload_from_request(request: Request, payload: ImagePayload | None) -> ImagePayload | None:
    content_type = request.headers.get("content-type", "")
    if payload is not None or "application/json" not in content_type:
        return payload

    try:
        body = await request.json()
    except Exception as exc:
        raise HTTPException(status_code=400, detail=f"Invalid JSON payload: {exc}") from exc

    try:
        return ImagePayload(**body)
    except Exception as exc:
        raise HTTPException(status_code=400, detail=f"Invalid image payload schema: {exc}") from exc


@app.on_event("startup")
async def startup_event() -> None:
    logger.info("Initializing AI services")
    app.state.face_service.initialize()
    app.state.clothes_service.initialize()


@app.get("/health")
async def health() -> dict:
    return {
        "status": "ok",
        "faceEngineReady": app.state.face_service.is_ready(),
        "clothesEngineReady": app.state.clothes_service.model is not None,
        "employeeEmbeddings": len(app.state.face_service.employee_embeddings),
    }


@app.post("/api/face-recognition", response_model=FaceRecognitionResponse)
async def face_recognition(
    request: Request,
    cameraId: str | None = None,
    timestamp: str | None = None,
    file: UploadFile | None = File(default=None),
    payload: ImagePayload | None = Body(default=None),
    _: str = Depends(verify_api_key),
) -> FaceRecognitionResponse:
    payload = await _hydrate_payload_from_request(request, payload)
    image, payload_camera_id, payload_timestamp = await _resolve_image(file, payload)
    resolved_camera_id = cameraId or payload_camera_id or "unknown-camera"
    resolved_timestamp = timestamp or payload_timestamp or _iso_now()

    recognized = app.state.face_service.recognize_faces(image)

    if not recognized:
        recognized = [{"employeeId": "unknown", "confidence": 0.0, "bbox": None}]
        message = "No face recognized or face engine unavailable"
    else:
        message = "Face recognition completed"

    return FaceRecognitionResponse(
        cameraId=resolved_camera_id,
        timestamp=resolved_timestamp,
        results=[FaceDetectionResult(**item) for item in recognized],
        message=message,
    )


@app.post("/api/face-register", response_model=FaceRegisterResponse)
async def face_register(
    employeeId: str,
    request: Request,
    file: UploadFile | None = File(default=None),
    payload: ImagePayload | None = Body(default=None),
    _: str = Depends(verify_api_key),
) -> FaceRegisterResponse:
    payload = await _hydrate_payload_from_request(request, payload)

    image, _, _ = await _resolve_image(file, payload)

    try:
        output_path = app.state.face_service.register_employee_from_image(employeeId, image)
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    except RuntimeError as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc

    return FaceRegisterResponse(
        employeeId=employeeId,
        status="registered",
        message=f"Embedding saved to {output_path}",
    )


@app.post("/api/clothes-detection", response_model=ClothesDetectionResponse)
async def clothes_detection(
    request: Request,
    cameraId: str | None = None,
    timestamp: str | None = None,
    file: UploadFile | None = File(default=None),
    payload: ImagePayload | None = Body(default=None),
    _: str = Depends(verify_api_key),
) -> ClothesDetectionResponse:
    payload = await _hydrate_payload_from_request(request, payload)
    image, payload_camera_id, payload_timestamp = await _resolve_image(file, payload)
    resolved_camera_id = cameraId or payload_camera_id or "unknown-camera"
    resolved_timestamp = timestamp or payload_timestamp or _iso_now()

    counts, total_persons = app.state.clothes_service.detect_clothes_colors(image)

    if not counts:
        return ClothesDetectionResponse(
            cameraId=resolved_camera_id,
            timestamp=resolved_timestamp,
            totalPersons=total_persons,
            counts=[],
            dominantColor="NONE",
            message="No person detected or clothes engine unavailable",
        )

    sorted_counts = counts.most_common()
    dominant_color = sorted_counts[0][0]

    return ClothesDetectionResponse(
        cameraId=resolved_camera_id,
        timestamp=resolved_timestamp,
        totalPersons=total_persons,
        counts=[ColorCount(color=color, count=count) for color, count in sorted_counts],
        dominantColor=dominant_color,
        message="Clothes color detection completed",
    )


if __name__ == "__main__":
    import uvicorn

    uvicorn.run("app.main:app", host=settings.app_host, port=settings.app_port, reload=True)
