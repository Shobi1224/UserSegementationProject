# User Segmentation Implementation - StarRocks Aggregate Tables

## Overview
Comprehensive user segmentation system leveraging **StarRocks aggregate table features** for real-time analytics.

## ✅ Implemented Features

### 1. **Multiple Segmentation Types**
- **Activity Segmentation**: HIGHLY_ACTIVE, ACTIVE, INACTIVE, NEW
- **RFM Segmentation**: Recency, Frequency, Monetary scoring
- **Demographic Segmentation**: Age groups + Gender + Income bands
- **Category Interest**: Real-time scoring (View=1, Cart=3, Purchase=10)

### 2. **Event Types Generated**
- **Purchase Events**: Every 5 seconds (1-2 events)
- **View Events**: Every 3 seconds (2-4 events)
- **Add-to-Cart Events**: Every 4 seconds (1-2 events)

### 3. **Product Categories**
- Electronics
- Clothing
- Food
- Books
- Sports

### 4. **User Profiles (10 Test Users)**
Pre-loaded at startup:
- **user_001** to **user_010**
- Age: 25-55
- Gender: M/F
- Cities: New York, Los Angeles, Chicago, Houston, Phoenix
- Income Bands: Low, Medium, High

### 5. **Kafka Topics**
- `purchase-events`
- `interaction-events` (views + carts)
- `user-profiles`

## StarRocks Aggregate Tables (Efficient!)

### ✨ Key Advantage
**NO manual GROUP BY queries needed** - StarRocks automatically maintains pre-aggregated data!

### Tables:

#### 1. `user_purchase_metrics` (AGGREGATE TABLE)
```sql
CREATE TABLE user_purchase_metrics (
  user_id VARCHAR(100) NOT NULL,
  total_purchases BIGINT SUM DEFAULT '0',
  total_amount DECIMAL(18, 2) SUM DEFAULT '0.00',
  last_purchase_date DATETIME MAX NOT NULL
) AGGREGATE KEY(user_id);
```
- Auto-aggregates purchase counts and amounts
- Updates incrementally on each new purchase event

#### 2. `user_category_interest` (AGGREGATE TABLE)
```sql
CREATE TABLE user_category_interest (
  user_id VARCHAR(100) NOT NULL,
  category VARCHAR(100) NOT NULL,
  view_score BIGINT SUM DEFAULT '0',
  cart_score BIGINT SUM DEFAULT '0',
  purchase_score BIGINT SUM DEFAULT '0',
  last_interaction DATETIME MAX NOT NULL
) AGGREGATE KEY(user_id, category);
```
- Tracks user interest per category
- Scoring: View=1, Cart=3, Purchase=10
- Auto-aggregates scores as events arrive

#### 3. `user_segments` (UNIQUE TABLE)
Stores final segmentation results:
- `activity_segment`: User activity level
- `rfm_segment`: RFM classification
- `demographic_segment`: Demographic grouping
- Metrics: total_purchases, total_amount, recency_days

## Implementation Highlights

### Activity Segmentation
```java
repository.performActivitySegmentation(
    highlyActiveMinPurchases,  // 10
    highlyActiveMinAmount,     // 1000.0
    activeMinPurchases,        // 3
    activeMinAmount            // 300.0
);
```
- Queries `user_purchase_metrics` aggregate table (no GROUP BY!)
- Classifies users based on purchase behavior

### RFM Segmentation
```java
repository.performRFMSegmentation();
```
- Recency: Last 7 days = High, 7-30 = Medium, >30 = Low
- Frequency: 10+ = High, 3-9 = Medium, <3 = Low
- Monetary: $1000+ = High, $300-1000 = Medium, <$300 = Low
- Result: `R_High_F_Medium_M_High` format

### Demographic Segmentation
```java
repository.performDemographicSegmentation();
```
- Combines user_profile with purchase metrics
- Format: `Young_M_High`, `Middle_F_Medium`, etc.

### Category Interest (Real-time)
Updated automatically on every interaction:
- Views: +1 point
- Add to Cart: +3 points
- Purchase: +10 points

Query top interests:
```sql
SELECT 
  user_id,
  category,
  (view_score + cart_score + purchase_score) AS interest_score
FROM user_category_interest
WHERE last_interaction >= NOW() - INTERVAL 30 DAY
ORDER BY interest_score DESC;
```

## Next Steps

### 1. Apply Schema to StarRocks
```bash
docker exec -i starrocks mysql -uroot -P9030 < init-starrocks.sql
```

### 2. Restart Application
```bash
mvn clean package -DskipTests
mvn spring-boot:run
```

### 3. Monitor Events
Watch for:
- ✅ 10 user profiles created at startup
- ✅ Purchase events generating (every 5s)
- ✅ View events generating (every 3s)
- ✅ Cart events generating (every 4s)
- ✅ Segmentation running every 1 minute

### 4. Create Superset Dashboards

#### Dashboard 1: Activity Segmentation
```sql
SELECT 
    activity_segment,
    COUNT(*) as user_count,
    AVG(total_purchases) as avg_purchases,
    AVG(total_amount) as avg_amount
FROM user_segments
GROUP BY activity_segment;
```

#### Dashboard 2: RFM Distribution
```sql
SELECT 
    rfm_segment,
    COUNT(*) as user_count,
    AVG(recency_days) as avg_recency,
    AVG(total_purchases) as avg_frequency,
    AVG(total_amount) as avg_monetary
FROM user_segments
GROUP BY rfm_segment;
```

#### Dashboard 3: Demographic Breakdown
```sql
SELECT 
    demographic_segment,
    COUNT(*) as user_count,
    SUM(total_amount) as total_revenue
FROM user_segments
GROUP BY demographic_segment
ORDER BY total_revenue DESC;
```

#### Dashboard 4: Category Interest Heatmap
```sql
SELECT 
    u.user_id,
    c.category,
    (c.view_score + c.cart_score + c.purchase_score) as interest_score,
    u.activity_segment
FROM user_category_interest c
JOIN user_segments u ON c.user_id = u.user_id
WHERE c.last_interaction >= NOW() - INTERVAL 7 DAY
ORDER BY interest_score DESC;
```

## Benefits of StarRocks Aggregate Tables

### ✅ Performance
- **No GROUP BY overhead** - pre-aggregated data
- **Incremental updates** - only affected rows updated
- **Real-time analytics** - instant query results

### ✅ Simplicity
- **Less Java code** - database handles aggregation
- **Automatic maintenance** - no manual refresh needed
- **Single source of truth** - aggregate tables always current

### ✅ Scalability
- **Efficient for large datasets** - scales with user growth
- **Reduced computation** - aggregation happens at insert time
- **Fast queries** - no full table scans needed

## File Changes Summary

### New Models
- `UserProfile.java`
- `InteractionEvent.java`
- Updated `PurchaseEvent.java` (added product_id, category)

### New DTOs
- `UserProfileRequest.java`
- `InteractionEventRequest.java`
- Updated `PurchaseEventRequest.java`

### Updated Services
- `EventSimulatorService.java` - generates 3 event types
- `KafkaProducerService.java` - sends to 3 topics
- `KafkaConsumerService.java` - consumes from 3 topics
- `SegmentationService.java` - runs all segmentation types
- `UserProfileService.java` - NEW: pre-loads 10 profiles

### Updated Repository
- `StarRocksRepository.java` - comprehensive aggregate table support

### Updated Configuration
- `application.yml` - 3 Kafka topics configured
- `KafkaProducerConfig.java` - 3 producer templates
- `init-starrocks.sql` - NEW schema with aggregate tables

## Testing

### Verify Profiles Loaded
```sql
SELECT * FROM user_profile ORDER BY user_id;
-- Should show 10 users with demographics
```

### Check Event Flow
```sql
-- Purchase events
SELECT COUNT(*) FROM purchase_events;

-- Interaction events
SELECT COUNT(*) FROM interaction_events;

-- Aggregate metrics (auto-updated!)
SELECT * FROM user_purchase_metrics ORDER BY total_amount DESC;
```

### View Category Interest
```sql
SELECT 
    user_id,
    category,
    view_score,
    cart_score,
    purchase_score,
    (view_score + cart_score + purchase_score) as total_score
FROM user_category_interest
ORDER BY total_score DESC
LIMIT 20;
```

### Check Segmentation Results
```sql
SELECT 
    activity_segment,
    rfm_segment,
    demographic_segment,
    total_purchases,
    total_amount,
    recency_days
FROM user_segments
ORDER BY total_amount DESC;
```

## Troubleshooting

### No events showing?
- Check Kafka is running: `docker ps | grep kafka`
- Check application logs for errors
- Verify topics created: `docker exec kafka kafka-topics --list --bootstrap-server localhost:9092`

### Segmentation not updating?
- Check schedule is running (every 1 minute)
- Verify aggregate tables have data: `SELECT * FROM user_purchase_metrics;`
- Check application logs for segmentation completion messages

### Category interest scores all zero?
- Ensure interaction events are being consumed
- Check `user_category_interest` table has entries
- Verify scoring logic in KafkaConsumerService

---

**Ready to run!** The system now uses StarRocks aggregate tables for efficient, real-time user segmentation across multiple dimensions.
