
@echo off
rem Keycloak MeteoSphere - Port 8180

set "KEYCLOAK_HOME=%USERPROFILE%\keycloak-26.8.4"
set "JAVA_HOME=%USERPROFILE%\.jdks\ms-17.0.18"

set "KC_BOOTSTRAP_ADMIN_USERNAME=admin"
set "KC_BOOTSTRAP_ADMIN_PASSWORD=admin"

if not exist "%KEYCLOAK_HOME%\bin\kc.bat" (
    echo ERREUR : Installation Keycloak introuvable.
    pause
    exit /b 1
)

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo ERREUR : Java introuvable.
    pause
    exit /b 1
)

if not exist "%KEYCLOAK_HOME%\data\import" mkdir "%KEYCLOAK_HOME%\data\import"

copy /Y "%~dp0MeteoSphere-realm.json" "%KEYCLOAK_HOME%\data\import\"
xcopy /E /I /Y /Q "%~dp0themes" "%KEYCLOAK_HOME%\themes"

call "%KEYCLOAK_HOME%\bin\kc.bat" start-dev --http-port=8180 --import-realm

pause

