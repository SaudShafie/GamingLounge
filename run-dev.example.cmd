@echo off
setlocal EnableExtensions
cd /d "%~dp0"

REM Copy to run-dev.cmd (gitignored), fill values, run it.

set "ULTRAMSG_INSTANCE_ID=YOUR_INSTANCE_ID"
set "ULTRAMSG_TOKEN=YOUR_ULTRAMSG_TOKEN"
set "MAIL_USERNAME=your.address@gmail.com"
set "MAIL_PASSWORD=your_google_app_password"
set "OPENAI_API_KEY=sk-proj-your_openai_key"
set "OPINE_API_KEY=key_your_opine_api_key"

echo.
echo [%TIME%] Starting Spring Boot...
echo.

call "%~dp0mvnw.cmd" spring-boot:run
exit /b %ERRORLEVEL%
