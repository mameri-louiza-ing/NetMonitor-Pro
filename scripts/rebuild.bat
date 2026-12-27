@echo off
setlocal
cd /d "%~dp0.."
call npm --prefix frontend ci
if errorlevel 1 exit /b 1
call npm --prefix frontend run build
if errorlevel 1 exit /b 1
if exist portable\build rmdir /s /q portable\build
mkdir portable\build\classes\static
xcopy /E /I /Y backend\src\main\resources\static portable\build\classes\static >nul
javac --release 21 -encoding UTF-8 -cp "portable\lib\*" -d portable\build\classes portable\src\dz\netmonitor\*.java
if errorlevel 1 exit /b 1
jar --create --file portable\netmonitor.jar --main-class dz.netmonitor.WebApp -C portable\build\classes .
