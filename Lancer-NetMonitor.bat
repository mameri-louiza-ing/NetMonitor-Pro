@echo off
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 (
 echo Java 21 introuvable. Installez JDK 21 et ajoutez-le au PATH.
 pause
 exit /b 1
)
echo NetMonitor Pro - Mode local par defaut
echo Ouvrez http://localhost:8080 dans votre navigateur.
java -cp "portable\netmonitor.jar;portable\lib\*" dz.netmonitor.WebApp
pause
