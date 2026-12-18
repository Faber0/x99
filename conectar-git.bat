@echo off
rem Liga a pasta D:\X99 ao repositorio GitHub Faber0/X99 (rodar uma vez)
cd /d "%~dp0"
where git >nul 2>nul || (echo [ERRO] Git nao instalado: https://git-scm.com & pause & exit /b 1)
if exist .git (echo Ja e um repositorio git. & git status & pause & exit /b 0)
git init -b main
git remote add origin https://github.com/Faber0/X99.git
git fetch origin
git reset origin/main
git branch --set-upstream-to=origin/main main
git status
echo.
echo Pronto. Abrindo no VS Code...
code .
pause
