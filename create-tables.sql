CREATE DATABASE IF NOT EXISTS user_segmentation;

USE user_segmentation;

CREATE TABLE IF NOT EXISTS purchase_events (
    event_id VARCHAR(255) NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    purchase_id VARCHAR(255) NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    event_timestamp DATETIME NOT NULL
)
ENGINE=OLAP
DUPLICATE KEY(event_id)
DISTRIBUTED BY HASH(user_id) BUCKETS 10
PROPERTIES (
    "replication_num" = "1"
);

CREATE TABLE IF NOT EXISTS user_segments (
    user_id VARCHAR(100) NOT NULL,
    segment VARCHAR(50) NOT NULL,
    total_purchases INT NOT NULL,
    total_amount DECIMAL(12, 2) NOT NULL,
    last_purchase_date DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
)
ENGINE=OLAP
UNIQUE KEY(user_id)
DISTRIBUTED BY HASH(user_id) BUCKETS 10
PROPERTIES (
    "replication_num" = "1"
);

SHOW TABLES;
