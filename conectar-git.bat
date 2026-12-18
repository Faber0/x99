@echo off
rem Liga a pasta D:\X99 ao repositorio GitHub Faber0/X99 (rodar uma vez) e abre no VS Code
cd /d "%~dp0"
where git >nul 2>nul || (echo [ERRO] Git nao instalado: https://git-scm.com & pause & exit /b 1)
if not exist .git (
  git init -b main
  git remote add origin https://github.com/Faber0/X99.git
  git fetch origin
  git reset --hard origin/main
  git branch --set-upstream-to=origin/main main
)
git status
echo Abrindo no VS Code...
code .
pause
