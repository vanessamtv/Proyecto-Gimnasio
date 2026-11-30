@echo off
REM Inicia Imperium Cross en http://localhost:8089 (doble clic o "iniciar.bat" en la terminal)
cd /d "%~dp0"
set "JAVA_HOME=C:\Program Files\Java\jdk-25.0.2"
set "PATH=%JAVA_HOME%\bin;C:\Windows\System32\WindowsPowerShell\v1.0;%PATH%"
set "DB_PASSWORD=tsukiyo"
set "PORT=8089"
call mvnw.cmd spring-boot:run
pause
