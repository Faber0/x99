@echo off
call "%~dp0_config.bat" || exit /b 1
echo Restaurando CAMERA e MICROFONE de: %APPS%
for %%P in (%APPS%) do (
  echo --- %%P ---
  %ADB% shell pm clear-permission-flags %%P android.permission.CAMERA user-fixed
  %ADB% shell pm clear-permission-flags %%P android.permission.RECORD_AUDIO user-fixed
  %ADB% shell appops set %%P CAMERA default
  %ADB% shell appops set %%P RECORD_AUDIO default
  %ADB% shell pm grant %%P android.permission.CAMERA
  %ADB% shell pm grant %%P android.permission.RECORD_AUDIO
)
echo.
echo Pronto.
pause
