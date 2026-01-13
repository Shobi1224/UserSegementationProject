-- StarRocks Aggregate Table for User Statistics
-- This table automatically maintains pre-aggregated statistics as purchase events arrive

USE user_segmentation;

-- Create aggregate table with automatic aggregation
CREATE TABLE IF NOT EXISTS user_purchase_stats (
    user_id VARCHAR(50),
    total_purchases BIGINT SUM,
    total_amount DECIMAL(10, 2) SUM,
    last_purchase_date DATETIME MAX
) AGGREGATE KEY (user_id)
DISTRIBUTED BY HASH(user_id) BUCKETS 10;

-- Note: StarRocks will automatically maintain this aggregate table
-- When querying, use: SELECT user_id, total_purchases, total_amount, last_purchase_date FROM user_purchase_stats
