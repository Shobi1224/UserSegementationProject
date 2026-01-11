# Superset Configuration Guide

## Connecting StarRocks to Superset

### Step 1: Install MySQL Python Driver

If not already installed in Superset container:

```bash
docker exec -it superset pip install mysqlclient
docker exec -it superset superset db upgrade
```

### Step 2: Add Database Connection

1. Login to Superset: http://localhost:8088
   - Username: `admin`
   - Password: `admin`

2. Navigate to: **Settings** → **Database Connections** → **+ DATABASE**

3. Select **MySQL** from the list

4. Fill in connection details:
   ```
   Display Name: StarRocks User Segmentation
   SQLAlchemy URI: mysql://root@starrocks-fe:9030/user_segmentation
   ```

5. Click **Test Connection** → **Connect**

### Step 3: Add Datasets

1. Go to: **Data** → **Datasets** → **+ DATASET**

2. Add these tables:
   - **purchase_events**
   - **user_segments**

### Step 4: Create Charts

#### Chart 1: Segment Distribution (Pie Chart)

1. Click **+ CHART**
2. Choose dataset: `user_segments`
3. Visualization Type: **Pie Chart**
4. Configuration:
   - **Dimension**: `segment`
   - **Metric**: `COUNT(*)`
5. Save as: "User Segment Distribution"

#### Chart 2: Total Revenue by Segment (Bar Chart)

1. Click **+ CHART**
2. Choose dataset: `user_segments`
3. Visualization Type: **Bar Chart**
4. Configuration:
   - **Dimension**: `segment`
   - **Metric**: `SUM(total_amount)`
   - **Sort**: Descending by sum
5. Save as: "Total Revenue by Segment"

#### Chart 3: Top 10 Users by Spending (Table)

1. Click **+ CHART**
2. Choose dataset: `user_segments`
3. Visualization Type: **Table**
4. Configuration:
   - **Columns**: `user_id`, `segment`, `total_purchases`, `total_amount`
   - **Metrics**: None (use columns only)
   - **Sort**: `total_amount` DESC
   - **Row Limit**: 10
5. Save as: "Top 10 Users"

#### Chart 4: Purchase Activity Timeline (Line Chart)

1. Click **+ CHART**
2. Choose dataset: `purchase_events`
3. Visualization Type: **Time-series Line Chart**
4. Configuration:
   - **Time Column**: `event_timestamp`
   - **Metric**: `COUNT(*)`
   - **Time Grain**: Hour
   - **Time Range**: Last 7 days
5. Save as: "Purchase Activity Timeline"

### Step 5: Create Dashboard

1. Go to: **Dashboards** → **+ DASHBOARD**
2. Name: "User Segmentation Dashboard"
3. Click **EDIT DASHBOARD**
4. Drag and arrange your saved charts:
   - Top row: Segment Distribution (left), Total Revenue by Segment (right)
   - Middle row: Purchase Activity Timeline (full width)
   - Bottom row: Top 10 Users (full width)
5. Click **SAVE**

## Sample SQL Queries for Custom Charts

### Active Users Last 7 Days
```sql
SELECT 
    DATE(event_timestamp) as date,
    COUNT(DISTINCT user_id) as active_users
FROM purchase_events
WHERE event_timestamp >= DATE_SUB(NOW(), INTERVAL 7 DAY)
GROUP BY DATE(event_timestamp)
ORDER BY date
```

### Average Purchase Amount by Segment
```sql
SELECT 
    segment,
    AVG(total_amount) as avg_amount,
    AVG(total_purchases) as avg_purchases
FROM user_segments
GROUP BY segment
```

### Segment Transition Over Time
```sql
WITH segment_history AS (
    SELECT 
        user_id,
        segment,
        updated_at,
        LAG(segment) OVER (PARTITION BY user_id ORDER BY updated_at) as previous_segment
    FROM user_segments
)
SELECT 
    previous_segment,
    segment as current_segment,
    COUNT(*) as user_count
FROM segment_history
WHERE previous_segment IS NOT NULL
    AND previous_segment != segment
GROUP BY previous_segment, segment
```

## Custom Filters

Add filters to your dashboard:

1. **Date Range Filter**
   - Edit Dashboard → ADD FILTER
   - Column: `event_timestamp`
   - Type: Time Range

2. **Segment Filter**
   - Edit Dashboard → ADD FILTER
   - Column: `segment`
   - Type: Value Select

## Tips

- **Refresh Data**: Set auto-refresh interval (Dashboard → ... → Auto Refresh)
- **Export Data**: Charts can be exported as CSV or images
- **SQL Lab**: Use SQL Lab for custom queries before creating charts
- **Cache**: Configure cache for better performance (Settings → Database → Advanced → Cache Timeout)

## Troubleshooting

**Connection Failed:**
```bash
# Verify StarRocks is accessible
docker exec superset ping starrocks-fe

# Check if database exists
docker exec starrocks-fe mysql -h localhost -P 9030 -u root -e "SHOW DATABASES;"
```

**No Data Showing:**
```bash
# Make sure application is running and generating events
curl http://localhost:8080/api/segments

# Check if segmentation has run
curl -X POST http://localhost:8080/api/segments/trigger
```
