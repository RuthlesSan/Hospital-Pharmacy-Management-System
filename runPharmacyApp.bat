@echo off
title Hospital Pharmacy System
color 0B
echo =============================================
echo      Starting Hospital Pharmacy System...
echo =============================================

REM Check if the JAR file exists
IF NOT EXIST "target\pharmacy-reminder-1.0-SNAPSHOT-shaded.jar" (
    echo  JAR file not found!
    echo  Running Maven build to generate it...
    mvn clean package > build_log.txt

    IF EXIST "target\pharmacy-reminder-1.0-SNAPSHOT-shaded.jar" (
        echo  Build completed successfully!
    ) ELSE (
        echo  Build failed. Check build_log.txt for errors.
        pause
        exit /b
    )
)

echo.
echo =============================================
echo      Launching the Application...
echo =============================================
echo.

java -jar target\pharmacy-reminder-1.0-SNAPSHOT-shaded.jar

echo.
echo =============================================
echo      Application Closed
echo =============================================
pause
