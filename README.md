AI Model Recommendation and Integration Project

This project implements two FastAPI AI services:
- Face Recognition Service using InsightFace
- Clothing Color Detection Service using YOLOv8n and OpenCV

Features
- REST API endpoints for both services
- API key protection through X-API-Key header
- Startup model initialization and health status endpoint
- Employee embedding loading from local .npy files
- Clothes color aggregation and dominant color output
- Structured logging and error handling

Project Structure
- app/main.py: FastAPI app and routes
- app/config.py: environment configuration
- app/security.py: API key validation dependency
- app/schemas.py: API response models
- app/services/face_service.py: InsightFace integration and embedding matching
- app/services/clothes_service.py: YOLO detection and color extraction
- data/employee_embeddings/: local employee embeddings (.npy)

Requirements
- Python 3.10+
- Optional GPU support for better performance

Installation
1. Create and activate a virtual environment.
2. Install dependencies:
   pip install -r requirements.txt
3. Copy environment file and adjust values:
   copy .env.example .env

Run
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload

API Endpoints
1. Health
- GET /health

2. Face Recognition
- POST /api/face-recognition
- Form fields:
  - cameraId: string
  - timestamp: string (optional)
  - file: image file
- Header:
  - X-API-Key: your API key

Example curl:
curl -X POST "http://localhost:8000/api/face-recognition?cameraId=cam-01&timestamp=2026-03-23T10:00:00Z" ^
  -H "X-API-Key: change-me" ^
  -F "file=@test.jpg"

3. Clothes Detection
- POST /api/clothes-detection
- Form fields:
  - cameraId: string
  - timestamp: string (optional)
  - file: image file
- Header:
  - X-API-Key: your API key

Example curl:
curl -X POST "http://localhost:8000/api/clothes-detection?cameraId=cam-01&timestamp=2026-03-23T10:00:00Z" ^
  -H "X-API-Key: change-me" ^
  -F "file=@test.jpg"

Employee Embeddings for Face Recognition
- Store one normalized embedding per employee in:
  data/employee_embeddings/<employeeId>.npy
- Example:
  data/employee_embeddings/employee_123.npy
- The service loads these files on startup.

Notes for Production
- Set API_KEY in .env and rotate it regularly.
- Use HTTPS and restrict network access between services.
- Consider model optimization (quantization, ONNX tuning).
- Add persistent storage for embeddings and audit logs.
- Add retries/timeouts in Spring Boot when calling AI endpoints.

Expected Data Flow
Camera -> FastAPI AI services -> Spring Boot backend -> Database -> Angular UI
