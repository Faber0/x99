@echo off
rem Pacotes alvo (separados por espaco)
set APPS=com.ubercab.driver com.app99.driver

rem Localiza o adb: PATH, depois D:\SDK, depois LocalAppData
set ADB=adb
where adb >nul 2>nul && goto :fim
if exist "D:\SDK\platform-tools\adb.exe" set ADB="D:\SDK\platform-tools\adb.exe" & goto :fim
if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" set ADB="%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" & goto :fim
echo [ERRO] adb nao encontrado. Instale o Android Platform Tools.
pause
exit /b 1
:fim
