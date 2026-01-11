# User Segmentation System

A real-time user segmentation system built with **Kafka**, **StarRocks**, and **Apache Superset** that segments users based on purchase behavior into **Highly Active**, **Active**, and **Inactive** categories.

## 🏗️ Architecture

```
Purchase Events → Kafka Topic → Java Consumer → StarRocks → Apache Superset
                       ↓
                Event Simulator
                       ↓
                  REST API
                       ↓
              Segmentation Engine
```

## 📊 Segmentation Rules

| Segment | Criteria |
|---------|----------|
| **Highly Active** | 10+ purchases OR total amount > $1,000 (last 30 days) |
| **Active** | 3-9 purchases OR total amount $300-$1,000 (last 30 days) |
| **Inactive** | < 3 purchases AND total amount < $300 (last 30 days) |

## 🚀 Quick Start

### Prerequisites

- **Java 17+**
- **Maven 3.6+**
- **Docker & Docker Compose**
- **MySQL Client** (for StarRocks initialization)

### 1. Start Infrastructure

```bash
# Start all services (Kafka, StarRocks, Superset)
docker-compose up -d

# Wait for services to be ready (30-60 seconds)
```

### 2. Initialize Database

**Windows:**
```bash
setup.bat
```

**Linux/Mac:**
```bash
chmod +x setup.sh
./setup.sh
```

This script will:
- Create StarRocks database and tables
- Create Kafka topic `purchase-events`

### 3. Run Application

```bash
mvn clean install
mvn spring-boot:run
```

Application will start on **http://localhost:8080**

## 📡 API Endpoints

### Event API

**Submit Purchase Event**
```bash
POST http://localhost:8080/api/events/purchase
Content-Type: application/json

{
  "userId": "user_001",
  "purchaseId": "purch_123456",
  "amount": 299.99
}
```

**Response:**
```json
{
  "status": "success",
  "message": "Purchase event submitted successfully",
  "eventId": "evt_550e8400-e29b-41d4-a716-446655440000",
  "timestamp": "2026-01-05T10:30:45"
}
```

### Segmentation API

**Get User Segment**
```bash
GET http://localhost:8080/api/segments/{userId}
```

**Get All Segments**
```bash
GET http://localhost:8080/api/segments
```

**Get Segments by Type**
```bash
GET http://localhost:8080/api/segments/type/HIGHLY_ACTIVE
GET http://localhost:8080/api/segments/type/ACTIVE
GET http://localhost:8080/api/segments/type/INACTIVE
```

**Trigger Manual Segmentation**
```bash
POST http://localhost:8080/api/segments/trigger
```

## 🔄 Event Flow

### 1. Event Production
- **Automatic**: Event simulator generates random purchase events every 5 seconds
- **Manual**: Submit events via REST API

### 2. Event Processing
- Kafka consumer receives events
- Validates and stores in StarRocks `purchase_events` table

### 3. Segmentation
- Runs automatically every 5 minutes (configurable)
- Calculates user metrics from last 30 days
- Updates `user_segments` table

### 4. Visualization
- Apache Superset connects to StarRocks
- Create dashboards to visualize segments

## 🗄️ Database Schema

### `purchase_events` Table
```sql
event_id         VARCHAR(255)   PRIMARY KEY
user_id          VARCHAR(100)   
purchase_id      VARCHAR(255)   
amount           DECIMAL(10,2)  
event_timestamp  DATETIME       
```

### `user_segments` Table
```sql
user_id           VARCHAR(100)   PRIMARY KEY
segment           VARCHAR(50)    (HIGHLY_ACTIVE, ACTIVE, INACTIVE)
total_purchases   INT            
total_amount      DECIMAL(12,2)  
last_purchase_date DATETIME      
updated_at        DATETIME       
```

## 🔧 Configuration

Edit [application.yml](src/main/resources/application.yml) to customize:

**Kafka Settings:**
```yaml
spring:
  kafka:
    bootstrap-servers: localhost:9092
```

**StarRocks Connection:**
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:9030/user_segmentation
    username: root
    password: 
```

**Segmentation Rules:**
```yaml
app:
  segmentation:
    cron: "0 */5 * * * ?"  # Every 5 minutes
    lookback-days: 30
    rules:
      highly-active:
        min-purchases: 10
        min-amount: 1000.0
      active:
        min-purchases: 3
        min-amount: 300.0
```

## 📊 Apache Superset Setup

1. **Access Superset**: http://localhost:8088
   - Username: `admin`
   - Password: `admin`

2. **Add StarRocks Connection**
   - Go to: Settings → Database Connections
   - Click: + DATABASE
   - Select: MySQL
   - Connection String:
     ```
     mysql://root@starrocks-fe:9030/user_segmentation
     ```

3. **Create Dataset**
   - Go to: Data → Datasets
   - Add `user_segments` table

4. **Build Dashboard**
   - Create charts:
     - Pie chart: Segment distribution
     - Bar chart: Total purchases by segment
     - Table: Top users by spend

## 🧪 Testing

**Generate Test Data:**
- Event simulator automatically generates 1-3 events every 5 seconds
- Creates 100 unique users (`user_001` to `user_100`)
- Random amounts: $10 - $500

**Manual Event Submission:**
```bash
curl -X POST http://localhost:8080/api/events/purchase \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user_042",
    "purchaseId": "test_001",
    "amount": 450.00
  }'
```

**Check Segmentation:**
```bash
curl http://localhost:8080/api/segments/user_042
```

## 🐳 Docker Services

| Service | Port | Description |
|---------|------|-------------|
| Kafka | 9092 | Message broker |
| Zookeeper | 2181 | Kafka coordination |
| StarRocks FE | 8030, 9030 | Database (Web UI, MySQL) |
| StarRocks BE | 8040 | Database backend |
| Superset | 8088 | Visualization |
| Spring Boot | 8080 | Application API |

**Useful Commands:**
```bash
# View logs
docker-compose logs -f kafka
docker-compose logs -f starrocks-fe

# Stop services
docker-compose down

# Stop and remove volumes
docker-compose down -v

# Restart single service
docker-compose restart kafka
```

## 📝 Monitoring

**Check Kafka Topic:**
```bash
docker exec kafka kafka-topics --list --bootstrap-server localhost:9092
docker exec kafka kafka-console-consumer --topic purchase-events --from-beginning --bootstrap-server localhost:9092
```

**Query StarRocks:**
```bash
mysql -h 127.0.0.1 -P 9030 -u root

USE user_segmentation;
SELECT COUNT(*) FROM purchase_events;
SELECT * FROM user_segments LIMIT 10;
SELECT segment, COUNT(*) FROM user_segments GROUP BY segment;
```

**Application Logs:**
```bash
# Check Spring Boot logs
tail -f logs/spring-boot-app.log
```

## 🎯 Features

✅ **Real-time Event Processing**: Kafka-based event streaming  
✅ **Automatic Segmentation**: Scheduled every 5 minutes  
✅ **REST API**: Submit events and query segments  
✅ **Event Simulation**: Automatic test data generation  
✅ **Type-safe Serialization**: Kafka JsonSerializer  
✅ **Configurable Rules**: Easily adjust segmentation criteria  
✅ **Production-ready**: Connection pooling, error handling, logging  

## 🔍 Troubleshooting

**StarRocks Connection Failed:**
```bash
# Check if StarRocks is ready
docker exec starrocks-fe mysql -h localhost -P 9030 -u root -e "SHOW DATABASES;"
```

**Kafka Not Receiving Events:**
```bash
# Check if topic exists
docker exec kafka kafka-topics --describe --topic purchase-events --bootstrap-server localhost:9092
```

**Application Won't Start:**
```bash
# Check if ports are available
netstat -an | findstr "8080 9030 9092"
```

## 📚 Project Structure

```
user-segmentation-system/
├── src/main/java/com/usersegmentation/
│   ├── config/              # Kafka configuration
│   ├── controller/          # REST API endpoints
│   ├── dto/                 # Data transfer objects
│   ├── model/               # Domain models
│   ├── repository/          # Database layer
│   └── service/             # Business logic
├── src/main/resources/
│   └── application.yml      # Configuration
├── docker-compose.yml       # Infrastructure
├── init-starrocks.sql       # Database schema
├── setup.sh / setup.bat     # Setup scripts
└── pom.xml                  # Maven dependencies
```

## 📄 License

MIT License

## 🤝 Contributing

Contributions welcome! Please open an issue or submit a pull request.

---

Built with ❤️ using Spring Boot, Kafka, StarRocks, and Superset
