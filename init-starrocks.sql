-- Create database
CREATE DATABASE IF NOT EXISTS user_segmentation;
USE user_segmentation;

-- Create purchase_events table
CREATE TABLE IF NOT EXISTS purchase_events (
    event_id VARCHAR(255) NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    purchase_id VARCHAR(255) NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    event_timestamp DATETIME NOT NULL,
    PRIMARY KEY (event_id)
)
ENGINE=OLAP
DUPLICATE KEY(event_id)
DISTRIBUTED BY HASH(user_id) BUCKETS 10
PROPERTIES (
    "replication_num" = "1",
    "storage_format" = "DEFAULT"
);

-- Create user_segments table
CREATE TABLE IF NOT EXISTS user_segments (
    user_id VARCHAR(100) NOT NULL,
    segment VARCHAR(50) NOT NULL,
    total_purchases INT NOT NULL DEFAULT 0,
    total_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    last_purchase_date DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (user_id)
)
ENGINE=OLAP
UNIQUE KEY(user_id)
DISTRIBUTED BY HASH(user_id) BUCKETS 10
PROPERTIES (
    "replication_num" = "1",
    "storage_format" = "DEFAULT"
);

-- Create indexes for better query performance
CREATE INDEX idx_user_id ON purchase_events(user_id);
CREATE INDEX idx_event_timestamp ON purchase_events(event_timestamp);
CREATE INDEX idx_segment ON user_segments(segment);

-- Verify tables created
SHOW TABLES;
