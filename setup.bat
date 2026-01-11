@echo off
echo ===================================
echo User Segmentation System Setup
echo ===================================

REM Wait for Kafka to be ready
echo Waiting for Kafka to start...
timeout /t 15 /nobreak >nul

REM Create Kafka topic
echo Creating Kafka topic: purchase-events...
docker exec kafka-segmentation kafka-topics --create ^
    --topic purchase-events ^
    --bootstrap-server localhost:9092 ^
    --partitions 3 ^
    --replication-factor 1 ^
    --if-not-exists

if %ERRORLEVEL% EQU 0 (
    echo √ Kafka topic created successfully
) else (
    echo × Kafka topic creation failed
)

echo.
echo ===================================
echo Kafka Setup Complete!
echo ===================================
echo.
echo Next steps:
echo 1. Initialize StarRocks database (run manually):
echo    - Connect to your existing StarRocks instance
echo    - Execute init-starrocks.sql script
echo.
echo 2. Update application.yml with your StarRocks connection details
echo.
echo 3. Start the Spring Boot application:
echo    mvn spring-boot:run
echo.
echo Services:
echo   - Kafka: localhost:9092
echo   - Application API: http://localhost:8080
echo ===================================
pause
