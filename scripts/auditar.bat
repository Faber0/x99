@echo off
call "%~dp0_config.bat" || exit /b 1
echo === Dispositivos ===
%ADB% devices
echo.
echo === Pacotes instalados com "uber" ou "99" no nome ===
%ADB% shell pm list packages | findstr /i "uber 99"
echo.
for %%P in (%APPS%) do (
  echo ===== %%P =====
  %ADB% shell dumpsys package %%P | findstr /i "CAMERA RECORD_AUDIO ACCESS_BACKGROUND_LOCATION"
  echo -- appops --
  %ADB% shell appops get %%P CAMERA
  %ADB% shell appops get %%P RECORD_AUDIO
  echo.
)
pause
