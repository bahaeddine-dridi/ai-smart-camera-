AI Attendance and Clothing Analytics - Full Stack

Architecture
- Frontend: Angular (web/frontend)
- Backend: Spring Boot 3 (web/management-system)
- Database: PostgreSQL
- AI Services: FastAPI (root app/)

Services and Ports
- FastAPI AI service: http://localhost:8000
- Spring Boot backend: http://localhost:8080
- Angular frontend: http://localhost:4200

1) Start PostgreSQL
Create database:
- ai

Backend connection is configured in:
- web/management-system/src/main/resources/application.properties

2) Start AI service (FastAPI)
From workspace root:
- pip install -r requirements.txt
- copy .env.example .env
- uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload

3) Start backend (Spring Boot)
From web/management-system:
- .\mvnw.cmd spring-boot:run

Swagger:
- http://localhost:8080/swagger-ui/index.html

4) Start frontend (Angular)
From web/frontend:
- npm install
- npm start

Or launch all services in external CMD windows from workspace root:
- start-services.cmd
- or PowerShell: ./start-services.ps1

Main pages:
- /dashboard
- /live-camera
- /employees
- /attendance
- /analytics

Live Camera Workflow
- Open /live-camera
- Click Start Camera and allow browser webcam access
- Click Analyze Once for a snapshot result
- Click Live Analyze for continuous frame analysis

Example API calls

Employee CRUD
- POST http://localhost:8080/api/employees
{
  "name": "Alice",
  "role": "Engineer",
  "faceEmbedding": "[0.1,0.2,0.3]",
  "active": true
}

- GET http://localhost:8080/api/employees
- PUT http://localhost:8080/api/employees/{id}
- DELETE http://localhost:8080/api/employees/{id}

Attendance ingestion
- POST http://localhost:8080/api/attendance
{
  "employeeId": 1,
  "cameraId": "cam-face-1",
  "timestamp": "2026-03-23T10:15:30",
  "status": "IN"
}

Clothes stats ingestion
- POST http://localhost:8080/api/clothes-stats
{
  "color": "RED",
  "count": 3,
  "cameraId": "cam-color-1",
  "timestamp": "2026-03-23T10:16:00"
}

AI-triggered ingestion
- POST http://localhost:8080/api/attendance/from-ai
{
  "cameraId": "cam-face-1",
  "timestamp": "2026-03-23T10:16:00",
  "imageBase64": "..."
}

- POST http://localhost:8080/api/clothes-stats/from-ai
{
  "cameraId": "cam-color-1",
  "timestamp": "2026-03-23T10:16:00",
  "imageBase64": "..."
}

Notes
- Backend uses retry for AI calls (3 attempts with backoff).
- Set ai.api-key in backend properties to match FastAPI API_KEY.
- Spring Security is basic and currently allows /api/** for easy local integration.
