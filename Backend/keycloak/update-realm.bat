@echo off
rem A lancer UNE fois, Keycloak demarre, si le royaume MeteoSphere existait deja :
rem Keycloak n'importe pas un royaume deja present. Les comptes existants sont conserves.
setlocal
if "%KEYCLOAK_HOME%"=="" set KEYCLOAK_HOME=%USERPROFILE%\keycloak-26.8.4
if "%JAVA_HOME%"=="" set JAVA_HOME=%USERPROFILE%\.jdks\ms-17.0.20.1
if not exist "%JAVA_HOME%\bin\java.exe" set JAVA_HOME=%USERPROFILE%\.jdks\ms-21.0.8
if "%KEYCLOAK_URL%"=="" set KEYCLOAK_URL=http://localhost:8180
set KCADM="%KEYCLOAK_HOME%\bin\kcadm.bat"
set CFG=--config "%TEMP%\kcadm-meteosphere.config"

call %KCADM% config credentials %CFG% --server %KEYCLOAK_URL% --realm master --user admin --password admin || goto erreur
rem 1. Activer la page d'inscription de Keycloak
call %KCADM% update realms/MeteoSphere %CFG% -s registrationAllowed=true || goto erreur
rem 2. Chaque nouveau compte recoit le role "user"
call %KCADM% add-roles %CFG% -r MeteoSphere --rname default-roles-meteosphere --cclientid air-et-sante --rolename user || goto erreur
rem 3. Angular passe par la redirection : pas de mot de passe dans Angular
for /f "delims=" %%i in ('call %KCADM% get clients %CFG% -r MeteoSphere -q clientId^=angular --fields id --format csv --noquotes') do set ANGULAR=%%i
call %KCADM% update clients/%ANGULAR% %CFG% -r MeteoSphere -s directAccessGrantsEnabled=false || goto erreur
rem 4. Numero unique "compteId" dans le token (message d'erreur normal s'il existe deja)
for /f "delims=" %%i in ('call %KCADM% get clients %CFG% -r MeteoSphere -q clientId^=air-et-sante --fields id --format csv --noquotes') do set AIR=%%i
call %KCADM% create clients/%ANGULAR%/protocol-mappers/models %CFG% -r MeteoSphere -f "%~dp0compteId-mapper.json"
call %KCADM% create clients/%AIR%/protocol-mappers/models %CFG% -r MeteoSphere -f "%~dp0compteId-mapper.json"
rem 5. Le client gateway reste celui de l'atelier : aucun droit d'administration (erreur normale s'il n'en avait pas)
call %KCADM% remove-roles %CFG% -r MeteoSphere --uusername service-account-gateway --cclientid realm-management --rolename manage-users
rem 6. Regles du nom d'utilisateur et de l'email, lues dans MeteoSphere-realm.json
set PROFIL=%TEMP%\meteosphere-profil.json
powershell -NoProfile -Command "$r = Get-Content -Raw -Encoding UTF8 '%~dp0MeteoSphere-realm.json' | ConvertFrom-Json; [IO.File]::WriteAllText($env:PROFIL, $r.components.'org.keycloak.userprofile.UserProfileProvider'[0].config.'kc.user.profile.config'[0])" || goto erreur
call %KCADM% update users/profile %CFG% -r MeteoSphere -f "%PROFIL%" || goto erreur
del "%PROFIL%" 2>nul
rem 7. Clients des autres microservices, avec leurs roles (ceux qui existent deja sont gardes)
set IMPORT=%TEMP%\meteosphere-clients.json
powershell -NoProfile -Command "$r = Get-Content -Raw -Encoding UTF8 '%~dp0MeteoSphere-realm.json' | ConvertFrom-Json; $i = @{ ifResourceExists = 'SKIP'; clients = $r.clients; roles = @{ client = $r.roles.client } }; [IO.File]::WriteAllText($env:IMPORT, (ConvertTo-Json $i -Depth 20))" || goto erreur
call %KCADM% create partialImport %CFG% -r MeteoSphere -f "%IMPORT%" || goto erreur
rem 8. Roles de ces clients : ahmed admin, amine user, et leur lecture par Angular (erreur normale s'ils existent deja)
for %%c in (prevision planificateur-voyages refuges signalements-vigilance ingestion stations-iot) do (
  call %KCADM% add-roles %CFG% -r MeteoSphere --rname default-roles-meteosphere --cclientid %%c --rolename user
  call %KCADM% add-roles %CFG% -r MeteoSphere --uusername ahmed --cclientid %%c --rolename admin
  call %KCADM% add-roles %CFG% -r MeteoSphere --uusername amine --cclientid %%c --rolename user
  powershell -NoProfile -Command "$r = Get-Content -Raw -Encoding UTF8 '%~dp0MeteoSphere-realm.json' | ConvertFrom-Json; $m = ($r.clients | Where-Object clientId -eq 'angular').protocolMappers | Where-Object name -eq 'roles %%c'; [IO.File]::WriteAllText($env:IMPORT, (ConvertTo-Json $m -Depth 5))"
  call %KCADM% create clients/%ANGULAR%/protocol-mappers/models %CFG% -r MeteoSphere -f "%IMPORT%"
)
rem 9. Comptes machine : l'import ne les cree pas. Stations appelle Ingestion avec le sien ; les capteurs ne peuvent qu'envoyer des mesures
for %%c in (stations-iot capteurs) do (
  for /f "delims=" %%i in ('call %KCADM% get clients %CFG% -r MeteoSphere -q clientId^=%%c --fields id --format csv --noquotes') do call %KCADM% update clients/%%i %CFG% -r MeteoSphere -s serviceAccountsEnabled=true || goto erreur
)
call %KCADM% add-roles %CFG% -r MeteoSphere --uusername service-account-capteurs --cclientid stations-iot --rolename capteur || goto erreur
del "%IMPORT%" 2>nul
del "%TEMP%\kcadm-meteosphere.config" 2>nul
echo Royaume MeteoSphere mis a jour.
exit /b 0

:erreur
del "%TEMP%\kcadm-meteosphere.config" 2>nul
echo ECHEC : verifier que Keycloak est demarre sur %KEYCLOAK_URL%.
exit /b 1
