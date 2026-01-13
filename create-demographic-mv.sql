CREATE MATERIALIZED VIEW mv_city_age_category_sales
REFRESH ASYNC START('2026-01-13 12:30:00') EVERY(INTERVAL 1 MINUTE)
AS
SELECT
  p.city,
  CASE
    WHEN p.age BETWEEN 18 AND 24 THEN '18–24'
    WHEN p.age BETWEEN 25 AND 34 THEN '25–34'
    WHEN p.age BETWEEN 35 AND 44 THEN '35–44'
    ELSE '45+'
  END AS age_group,
  pe.category,
  COUNT(*) AS total_purchases,
  SUM(pe.amount) AS total_spent
FROM user_profile p
JOIN purchase_events pe
  ON p.user_id = pe.user_id
GROUP BY p.city, age_group, pe.category;
