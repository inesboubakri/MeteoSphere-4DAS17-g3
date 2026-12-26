@echo off
rem Lance Refuges et Entraide sur http://localhost:8081 (Python 3.12 ou plus). Le premier lancement installe Django.
cd /d "%~dp0"
if not exist .venv\Scripts\python.exe python -m venv .venv || exit /b 1
fc /b requirements.txt .venv\installe.txt >nul 2>&1 || (
  .venv\Scripts\python -m pip install --disable-pip-version-check -r requirements.txt || exit /b 1
  copy /y requirements.txt .venv\installe.txt >nul
)
.venv\Scripts\python manage.py demarrer
