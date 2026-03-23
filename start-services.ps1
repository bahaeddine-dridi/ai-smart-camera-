$root = Split-Path -Parent $MyInvocation.MyCommand.Path

Start-Process cmd.exe -ArgumentList "/k .venv\Scripts\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload" -WorkingDirectory $root -WindowStyle Normal
Start-Process cmd.exe -ArgumentList "/k mvnw.cmd spring-boot:run `"-Dspring-boot.run.arguments=--spring.datasource.url=jdbc:postgresql://localhost:5432/postgres --spring.datasource.username=postgres --spring.datasource.password=132500`"" -WorkingDirectory "$root\web\management-system" -WindowStyle Normal
Start-Process cmd.exe -ArgumentList "/k set NG_CLI_ANALYTICS=false && npm start" -WorkingDirectory "$root\web\frontend" -WindowStyle Normal

Write-Host "Services launched in external CMD windows."
