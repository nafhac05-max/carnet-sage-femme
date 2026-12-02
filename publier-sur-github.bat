@echo off
setlocal
set "PATH=%SystemRoot%\System32;%SystemRoot%;%PATH%"
cd /d "%~dp0"

echo.
echo ===============================================
echo   Publication du Carnet de stage sur GitHub
echo ===============================================
echo.

where git >nul 2>&1
if errorlevel 1 (
  echo Git n'est pas installe : https://git-scm.com/download/win
  pause
  goto :eof
)

set GHUSER=
set GHREPO=
set /p GHUSER=Votre nom d'utilisateur GitHub : 
set /p GHREPO=Nom du depot (Entree = carnet-sage-femme) : 
if "%GHUSER%"=="" goto :nouser
if "%GHREPO%"=="" set GHREPO=carnet-sage-femme

echo.
echo [1/5] Depot local...
if not exist ".git" (
  git init
)

echo [2/5] Ajout des fichiers...
git add -A

echo [3/5] Enregistrement...
git -c user.name="%GHUSER%" -c user.email="%GHUSER%@users.noreply.github.com" commit -m "Carnet de stage - APK avec widgets" >nul 2>&1
git branch -M main

echo [4/5] Liaison avec GitHub...
git remote remove origin >nul 2>&1
git remote add origin https://github.com/%GHUSER%/%GHREPO%.git

echo [5/5] Envoi...
echo.
echo   Une fenetre peut s'ouvrir pour vous connecter a GitHub.
echo   Le depot doit exister et etre VIDE sur github.com.
echo.
git push -u origin main

echo.
if errorlevel 1 (
  echo ECHEC. Verifiez : depot cree et vide, nom exact, connexion.
) else (
  echo TERMINE.
  echo Ouvrez : https://github.com/%GHUSER%/%GHREPO%/actions
)
echo.
pause
goto :eof

:nouser
echo.
echo Nom d'utilisateur vide : rien n'a ete envoye.
pause
