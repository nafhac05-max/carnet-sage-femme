@echo off
setlocal
set "PATH=%SystemRoot%\System32;%SystemRoot%;%PATH%"
cd /d "%~dp0"

echo.
echo   Envoi du carnet vers GitHub...
echo.

git add -A
git -c user.name="nafhac05-max" -c user.email="nafhac05-max@users.noreply.github.com" commit -m "Carnet de stage - mise a jour" >nul 2>&1
git branch -M main
git remote remove origin >nul 2>&1
git remote add origin https://github.com/nafhac05-max/carnet-sage-femme.git

git push -u origin main

echo.
if errorlevel 1 (
  echo   ECHEC.
  echo   1^) Verifiez la connexion internet.
  echo   2^) Si une fenetre GitHub demande de vous connecter, connectez-vous.
  echo   3^) Relancez ce fichier.
) else (
  echo   TERMINE.
  echo   Ouvrez : https://github.com/nafhac05-max/carnet-sage-femme/actions
)
echo.
pause
