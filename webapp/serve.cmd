@echo off
rem Serveur de developpement de la webapp.
rem Double-cliquer ce fichier, puis ouvrir http://127.0.0.1:8000/
cd /d "%~dp0"
python -m http.server 8000 --bind 127.0.0.1
pause
