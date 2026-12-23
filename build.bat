@echo off
if not exist jars mkdir jars
for /d %%v in (Better-Carting-*) do (
  pushd "%%v"
  call gradlew.bat clean build && copy /y build\libs\*.jar ..\jars >nul || echo FAIL %%v
  popd
)
del /q jars\*-sources.jar 2>nul
pause
