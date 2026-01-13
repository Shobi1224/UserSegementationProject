
CREATE DATABASE IF NOT EXISTS user_segmentation;
USE user_segmentation;

-- 1. Purchase Events (with product and category info)
CREATE TABLE IF NOT EXISTS purchase_events (
    event_id VARCHAR(255) NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    product_id VARCHAR(255) NOT NULL,
    category VARCHAR(100) NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    event_time DATETIME NOT NULL
)
ENGINE=OLAP
DUPLICATE KEY(event_id)
DISTRIBUTED BY HASH(user_id) BUCKETS 10
PROPERTIES (
    "replication_num" = "1",
    "storage_format" = "DEFAULT"
);

-- 2. Interaction Events (view and add-to-cart)
CREATE TABLE IF NOT EXISTS interaction_events (
    event_id VARCHAR(255) NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    product_id VARCHAR(255) NOT NULL,
    category VARCHAR(100) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    event_time DATETIME NOT NULL
)
ENGINE=OLAP
DUPLICATE KEY(event_id)
DISTRIBUTED BY HASH(user_id) BUCKETS 10
PROPERTIES (
    "replication_num" = "1",
    "storage_format" = "DEFAULT"
);

-- 3. User Profile (demographic information)
CREATE TABLE IF NOT EXISTS user_profile (
    user_id VARCHAR(100) NOT NULL,
    age INT NOT NULL,
    gender VARCHAR(10) NOT NULL,
    city VARCHAR(100) NOT NULL,
    income_band VARCHAR(50) NOT NULL,
    updated_at DATETIME NOT NULL
)
ENGINE=OLAP
UNIQUE KEY(user_id)
DISTRIBUTED BY HASH(user_id) BUCKETS 10
PROPERTIES (
    "replication_num" = "1",
    "storage_format" = "DEFAULT"
);

-- 4. AGGREGATE TABLE: User Purchase Metrics (auto-maintained)
CREATE TABLE IF NOT EXISTS user_purchase_metrics (
    user_id VARCHAR(100) NOT NULL,
    total_purchases BIGINT SUM DEFAULT '0',
    total_amount DECIMAL(18, 2) SUM DEFAULT '0.00',
    last_purchase_date DATETIME MAX NOT NULL
)
ENGINE=OLAP
AGGREGATE KEY(user_id)
DISTRIBUTED BY HASH(user_id) BUCKETS 10
PROPERTIES (
    "replication_num" = "1",
    "storage_format" = "DEFAULT"
);

-- 5. AGGREGATE TABLE: User Category Interest (auto-maintained with scoring)
CREATE TABLE IF NOT EXISTS user_category_interest (
    user_id VARCHAR(100) NOT NULL,
    category VARCHAR(100) NOT NULL,
    view_score BIGINT SUM DEFAULT '0',
    cart_score BIGINT SUM DEFAULT '0',
    purchase_score BIGINT SUM DEFAULT '0',
    last_interaction DATETIME MAX NOT NULL
)
ENGINE=OLAP
AGGREGATE KEY(user_id, category)
DISTRIBUTED BY HASH(user_id) BUCKETS 10
PROPERTIES (
    "replication_num" = "1",
    "storage_format" = "DEFAULT"
);

-- 6. User Segments (result table for all segmentation types)
CREATE TABLE IF NOT EXISTS user_segments (
    user_id VARCHAR(100) NOT NULL,
    activity_segment VARCHAR(50),
    rfm_segment VARCHAR(50),
    demographic_segment VARCHAR(100),
    total_purchases INT NOT NULL DEFAULT '0',
    total_amount DECIMAL(12, 2) NOT NULL DEFAULT '0.00',
    last_purchase_date DATETIME,
    recency_days INT,
    updated_at DATETIME NOT NULL
)
ENGINE=OLAP
UNIQUE KEY(user_id)
DISTRIBUTED BY HASH(user_id) BUCKETS 10
PROPERTIES (
    "replication_num" = "1",
    "storage_format" = "DEFAULT"
);

SHOW TABLES;
