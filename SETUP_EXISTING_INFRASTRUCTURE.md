# Setup with Existing StarRocks & Superset

You already have StarRocks and Superset running. Here's how to integrate with them:

## Step 1: Start Only Kafka

```powershell
docker-compose up -d
```

This will start **only Kafka and Zookeeper** (StarRocks and Superset removed from compose file).

## Step 2: Find Your StarRocks Connection Details

Check your existing StarRocks container:

```powershell
# List all containers
docker ps

# Find StarRocks container name
docker ps | Select-String "starrocks"

# Check StarRocks ports
docker port <your-starrocks-container-name>
```

Common StarRocks ports:
- **MySQL Protocol**: 9030 (default)
- **HTTP**: 8030 (default)

## Step 3: Initialize StarRocks Database

**Option A: Using MySQL Client**
```powershell
# Connect to your existing StarRocks
mysql -h localhost -P 9030 -u root -p

# Run the init script
source C:/C1X/userSegmentation/init-starrocks.sql
```

**Option B: Using Docker Exec**
```powershell
# Copy SQL file to container
docker cp init-starrocks.sql <your-starrocks-container-name>:/tmp/

# Execute SQL
docker exec -i <your-starrocks-container-name> mysql -h localhost -P 9030 -u root < /tmp/init-starrocks.sql
```

**Option C: Manual Execution**
- Open StarRocks Web UI (usually http://localhost:8030)
- Copy/paste contents of `init-starrocks.sql` and execute

## Step 4: Update Application Configuration

Edit `src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    # Update these values to match YOUR StarRocks instance
    url: jdbc:mysql://localhost:9030/user_segmentation?useSSL=false&serverTimezone=UTC
    username: root
    password: your_password_if_any
```

**If StarRocks is on different host/port:**
```yaml
url: jdbc:mysql://your-host:your-port/user_segmentation?useSSL=false&serverTimezone=UTC
```

## Step 5: Create Kafka Topic

```powershell
.\setup.bat
```

Or manually:
```powershell
docker exec kafka-segmentation kafka-topics --create `
  --topic purchase-events `
  --bootstrap-server localhost:9092 `
  --partitions 3 `
  --replication-factor 1
```

## Step 6: Run the Application

```powershell
mvn spring-boot:run
```

## Step 7: Configure Superset (Optional)

If your existing Superset needs to connect to the new database:

1. Open your Superset instance
2. Go to: Settings → Database Connections → + DATABASE
3. Select: MySQL
4. Connection URI:
   ```
   mysql://root@localhost:9030/user_segmentation
   ```
5. Follow `SUPERSET_SETUP.md` for dashboard creation

## Verify Everything Works

**Test Kafka:**
```powershell
docker exec kafka-segmentation kafka-topics --list --bootstrap-server localhost:9092
```

**Test StarRocks:**
```powershell
mysql -h localhost -P 9030 -u root -e "USE user_segmentation; SHOW TABLES;"
```

**Test Application:**
```powershell
curl http://localhost:8080/api/events/health
```

## Troubleshooting

**StarRocks Connection Failed:**
- Check if StarRocks is running: `docker ps`
- Verify port: `docker port <starrocks-container>`
- Test connection: `mysql -h localhost -P 9030 -u root`

**Kafka Connection Failed:**
- Check if Kafka is running: `docker ps | Select-String kafka`
- Verify port 9092 is exposed

**Port Conflicts:**
If ports 9092 or 2181 are in use, edit `docker-compose.yml`:
```yaml
ports:
  - "19092:9092"  # Use different external port
```

Then update `application.yml`:
```yaml
spring:
  kafka:
    bootstrap-servers: localhost:19092
```
