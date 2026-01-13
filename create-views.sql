USE user_segmentation;

-- View for real-time user segments based on time since last purchase
CREATE OR REPLACE VIEW v_user_segments AS
SELECT 
  user_id,
  total_purchases,
  total_amount,
  last_purchase_date,
  TIMESTAMPDIFF(SECOND, last_purchase_date, NOW()) as seconds_since_purchase,
  CASE
    WHEN TIMESTAMPDIFF(SECOND, last_purchase_date, NOW()) <= 30 THEN 'HIGHLY_ACTIVE'
    WHEN TIMESTAMPDIFF(SECOND, last_purchase_date, NOW()) <= 90 THEN 'ACTIVE'
    ELSE 'INACTIVE'
  END AS segment
FROM user_purchase_metrics
ORDER BY seconds_since_purchase ASC;

-- View for inactivity countdown
CREATE OR REPLACE VIEW v_inactivity_countdown AS
SELECT
  user_id,
  total_purchases,
  TIMESTAMPDIFF(SECOND, last_purchase_date, NOW()) as seconds_idle,
  CASE
    WHEN TIMESTAMPDIFF(SECOND, last_purchase_date, NOW()) <= 30 THEN 'HIGHLY_ACTIVE'
    WHEN TIMESTAMPDIFF(SECOND, last_purchase_date, NOW()) <= 90 THEN 'ACTIVE'
    ELSE 'INACTIVE'
  END AS current_status,
  90 - TIMESTAMPDIFF(SECOND, last_purchase_date, NOW()) as seconds_until_inactive
FROM user_purchase_metrics
WHERE total_purchases > 0
ORDER BY seconds_idle DESC;
