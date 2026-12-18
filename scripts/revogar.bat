@echo off
call "%~dp0_config.bat" || exit /b 1
echo Revogando CAMERA e MICROFONE de: %APPS%
for %%P in (%APPS%) do (
  echo --- %%P ---
  %ADB% shell pm revoke %%P android.permission.CAMERA
  %ADB% shell pm revoke %%P android.permission.RECORD_AUDIO
  rem "ignore" = o app acha que tem acesso, mas recebe dados vazios
  %ADB% shell appops set %%P CAMERA ignore
  %ADB% shell appops set %%P RECORD_AUDIO ignore
  rem impede que o sistema re-conceda automaticamente
  %ADB% shell pm set-permission-flags %%P android.permission.CAMERA user-fixed
  %ADB% shell pm set-permission-flags %%P android.permission.RECORD_AUDIO user-fixed
)
echo.
echo Pronto. Rode auditar.bat para conferir.
pause
