#!/bin/bash

echo "==================================="
echo "User Segmentation System Setup"
echo "==================================="

# Wait for StarRocks FE to be ready
echo "Waiting for StarRocks FE to start..."
sleep 30

# Execute SQL initialization
echo "Initializing StarRocks database and tables..."
mysql -h localhost -P 9030 -u root < init-starrocks.sql

if [ $? -eq 0 ]; then
    echo "✓ StarRocks initialization completed successfully"
else
    echo "✗ StarRocks initialization failed"
    exit 1
fi

# Create Kafka topic
echo "Creating Kafka topic: purchase-events..."
docker exec kafka kafka-topics --create \
    --topic purchase-events \
    --bootstrap-server localhost:9092 \
    --partitions 3 \
    --replication-factor 1 \
    --if-not-exists

if [ $? -eq 0 ]; then
    echo "✓ Kafka topic created successfully"
else
    echo "✗ Kafka topic creation failed"
fi

echo ""
echo "==================================="
echo "Setup Complete!"
echo "==================================="
echo "Services available at:"
echo "  - Kafka: localhost:9092"
echo "  - StarRocks FE UI: http://localhost:8030"
echo "  - StarRocks MySQL: localhost:9030"
echo "  - Superset: http://localhost:8088 (admin/admin)"
echo "  - Application API: http://localhost:8080"
echo ""
echo "Start the Spring Boot application with:"
echo "  mvn spring-boot:run"
echo "==================================="
