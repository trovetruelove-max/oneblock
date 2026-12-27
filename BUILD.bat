@echo off
cd /d "%~dp0"
call gradlew.bat build
echo.
echo Neu thay BUILD SUCCESSFUL thi file mod nam trong thu muc build\libs
pause
