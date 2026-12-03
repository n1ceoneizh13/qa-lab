@echo off
rem Запуск тестов с UTF-8, чтобы русский текст в логах не превращался в кракозябры.
chcp 65001 >nul
call "%~dp0gradlew.bat" test --console=plain %*
