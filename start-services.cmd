@echo off
setlocal

set ROOT=%~dp0

start "AI Service" /D "%ROOT%" cmd /k ".venv\Scripts\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload"

start "Backend Service" /D "%ROOT%web\management-system" cmd /k "mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.datasource.url=jdbc:postgresql://localhost:5432/postgres --spring.datasource.username=postgres --spring.datasource.password=132500""

start "Frontend Service" /D "%ROOT%web\frontend" cmd /k "set NG_CLI_ANALYTICS=false && npm start"

echo Services launched in external CMD windows.
