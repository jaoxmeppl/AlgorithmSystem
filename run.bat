@echo off
rem run.bat = start the program, run.bat test = run the tests
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
    echo Java JDK 17 or newer is required: https://adoptium.net
    pause
    exit /b 1
)
javac -encoding UTF-8 -d out src\algosystem\search\*.java src\algosystem\tree\*.java src\algosystem\visual\*.java src\algosystem\app\*.java src\algosystem\test\*.java
if errorlevel 1 (
    pause
    exit /b 1
)
if "%1"=="test" (
    java -cp out algosystem.test.SelfTest
) else (
    java -cp out algosystem.app.Main
)
pause
