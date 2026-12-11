@echo off
rem Serveur de developpement de la webapp.
rem Sert la racine du depot : l'URL de la webapp est http://127.0.0.1:8000/webapp/
cd /d "%~dp0.."
echo Serveur : http://127.0.0.1:8000/webapp/
start "" powershell -NoProfile -WindowStyle Hidden -Command "Start-Sleep -Seconds 2; Start-Process 'http://127.0.0.1:8000/webapp/'"
python -m http.server 8000 --bind 127.0.0.1
pause
