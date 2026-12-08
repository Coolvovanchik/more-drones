@echo off
setlocal
cd /d "%~dp0"

if not defined JAVA_HOME set "JAVA_HOME=C:\Users\pinaplast\.jdks\jdk-21.0.12.1+1"
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [ERROR] Java 21 not found at "%JAVA_HOME%".
    echo Install a JDK 21 or set JAVA_HOME before running this file.
    pause
    exit /b 1
)

call gradlew.bat jar --no-daemon --console=plain
if errorlevel 1 (
    echo.
    echo [ERROR] Build failed. Send the text above to the agent.
    pause
    exit /b 1
)

echo.
if exist "build\libs\sahedDesktop.jar" (
    echo [OK] build\libs\sahedDesktop.jar
    echo Copy it to %%appdata%%\Mindustry\mods\ and restart the game.
) else (
    echo [ERROR] jar was not produced.
)
pause
