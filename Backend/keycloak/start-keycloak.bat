@echo off
rem Keycloak sans Docker, port 8180 (architecture globale)
rem Console : http://localhost:8180
if "%KEYCLOAK_HOME%"=="" set KEYCLOAK_HOME=%USERPROFILE%\keycloak-26.8.4
if "%JAVA_HOME%"=="" set JAVA_HOME=%USERPROFILE%\.jdks\ms-17.0.20.1
if not exist "%JAVA_HOME%\bin\java.exe" set JAVA_HOME=%USERPROFILE%\.jdks\ms-21.0.8
set KC_BOOTSTRAP_ADMIN_USERNAME=admin
set KC_BOOTSTRAP_ADMIN_PASSWORD=admin
if not exist "%KEYCLOAK_HOME%\data\import" mkdir "%KEYCLOAK_HOME%\data\import"
copy /Y "%~dp0MeteoSphere-realm.json" "%KEYCLOAK_HOME%\data\import\" >nul
rem Theme MeteoSphere (page de connexion)
xcopy /E /I /Y /Q "%~dp0themes" "%KEYCLOAK_HOME%\themes" >nul
call "%KEYCLOAK_HOME%\bin\kc.bat" start-dev --http-port=8180 --import-realm
