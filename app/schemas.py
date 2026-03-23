from pydantic import BaseModel, Field


class ImagePayload(BaseModel):
    cameraId: str
    timestamp: str | None = None
    imageBase64: str


class FaceRegisterResponse(BaseModel):
    employeeId: str
    status: str
    message: str


class FaceDetectionResult(BaseModel):
    employeeId: str
    confidence: float = Field(ge=0.0, le=1.0)
    bbox: list[float] | None = None


class FaceRecognitionResponse(BaseModel):
    cameraId: str
    timestamp: str
    results: list[FaceDetectionResult]
    message: str


class ColorCount(BaseModel):
    color: str
    count: int = Field(ge=0)


class ClothesDetectionResponse(BaseModel):
    cameraId: str
    timestamp: str
    totalPersons: int = Field(ge=0)
    counts: list[ColorCount]
    dominantColor: str
    message: str
