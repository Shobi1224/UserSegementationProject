package com.usersegmentation.repository;

import com.usersegmentation.model.PurchaseEvent;
import com.usersegmentation.model.InteractionEvent;
import com.usersegmentation.model.UserProfile;
import com.usersegmentation.model.UserSegment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
@Slf4j
public class StarRocksRepository {

    private final JdbcTemplate jdbcTemplate;


    
    public void insertPurchaseEvent(PurchaseEvent event) {
        String sql = "INSERT INTO purchase_events (event_id, user_id, product_id, category, amount, event_time) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        
        jdbcTemplate.update(sql,
                event.getEventId(),
                event.getUserId(),
                event.getProductId(),
                event.getCategory(),
                event.getAmount(),
                Timestamp.valueOf(event.getTimestamp()));
        
        log.debug("Inserted purchase event: {}", event.getEventId());
    }
    
    public void insertInteractionEvent(InteractionEvent event) {
        String sql = "INSERT INTO interaction_events (event_id, user_id, product_id, category, event_type, event_time) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        
        jdbcTemplate.update(sql,
                event.getEventId(),
                event.getUserId(),
                event.getProductId(),
                event.getCategory(),
                event.getEventType().name(),
                Timestamp.valueOf(event.getEventTime()));
        
        log.debug("Inserted interaction event: {} - {}", event.getEventType(), event.getEventId());
    }
    
    public void insertUserProfile(UserProfile profile) {
        String deleteSql = "DELETE FROM user_profile WHERE user_id = ?";
        jdbcTemplate.update(deleteSql, profile.getUserId());
        
        String sql = "INSERT INTO user_profile (user_id, age, gender, city, income_band, updated_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        
        jdbcTemplate.update(sql,
                profile.getUserId(),
                profile.getAge(),
                profile.getGender(),
                profile.getCity(),
                profile.getIncomeBand(),
                Timestamp.valueOf(profile.getUpdatedAt()));
        
        log.debug("Inserted/Updated user profile: {}", profile.getUserId());
    }

  
    public void updatePurchaseMetrics(PurchaseEvent event) {
        String sql = "INSERT INTO user_purchase_metrics (user_id, total_purchases, total_amount, last_purchase_date) " +
                     "VALUES (?, 1, ?, ?)";
        
        jdbcTemplate.update(sql,
                event.getUserId(),
                event.getAmount(),
                Timestamp.valueOf(event.getTimestamp()));
        
        log.debug("Updated purchase metrics for user: {}", event.getUserId());
    }
    
  
    public void updateCategoryInterest(String userId, String category, int purchaseScore, int viewScore, int cartScore) {
        String sql = "INSERT INTO user_category_interest " +
                     "(user_id, category, view_score, cart_score, purchase_score, last_interaction) " +
                     "VALUES (?, ?, ?, ?, ?, NOW())";
        
        jdbcTemplate.update(sql, userId, category, viewScore, cartScore, purchaseScore);
        
        log.debug("Updated category interest for user: {}, category: {}", userId, category);
    }

   
    public void performActivitySegmentation(
            int highlyActiveMinPurchases,
            int activeMinPurchases) {
        
        String sql = """
            INSERT INTO user_segments 
                (user_id, activity_segment, total_purchases, total_amount, last_purchase_date, updated_at)
            SELECT 
                user_id,
                CASE 
                    WHEN TIMESTAMPDIFF(SECOND, last_purchase_date, NOW()) <= 30 THEN 'HIGHLY_ACTIVE'
                    WHEN TIMESTAMPDIFF(SECOND, last_purchase_date, NOW()) <= 90 THEN 'ACTIVE'
                    WHEN total_purchases = 0 THEN 'NEW'
                    ELSE 'INACTIVE'
                END as activity_segment,
                total_purchases,
                total_amount,
                last_purchase_date,
                NOW() as updated_at
            FROM user_purchase_metrics
            ON DUPLICATE KEY UPDATE 
                activity_segment = VALUES(activity_segment),
                total_purchases = VALUES(total_purchases),
                total_amount = VALUES(total_amount),
                last_purchase_date = VALUES(last_purchase_date),
                updated_at = VALUES(updated_at)
            """;
        
        jdbcTemplate.update(sql);
        
        log.info("Activity segmentation: HIGHLY_ACTIVE (<30s), ACTIVE (<90s), INACTIVE (>90s)");
    }
    
   
    public void performRFMSegmentation() {
        String sql = """
            INSERT INTO user_segments 
                (user_id, rfm_segment, recency_days, total_purchases, total_amount, updated_at)
            SELECT 
                m.user_id,
                CONCAT(
                    CASE 
                        WHEN DATEDIFF(NOW(), m.last_purchase_date) <= 7 THEN 'R_High'
                        WHEN DATEDIFF(NOW(), m.last_purchase_date) <= 30 THEN 'R_Medium'
                        ELSE 'R_Low'
                    END, '_',
                    CASE 
                        WHEN m.total_purchases >= 10 THEN 'F_High'
                        WHEN m.total_purchases >= 3 THEN 'F_Medium'
                        ELSE 'F_Low'
                    END, '_',
                    CASE 
                        WHEN m.total_amount >= 1000 THEN 'M_High'
                        WHEN m.total_amount >= 300 THEN 'M_Medium'
                        ELSE 'M_Low'
                    END
                ) as rfm_segment,
                DATEDIFF(NOW(), m.last_purchase_date) as recency_days,
                m.total_purchases,
                m.total_amount,
                NOW() as updated_at
            FROM user_purchase_metrics m
            ON DUPLICATE KEY UPDATE 
                rfm_segment = VALUES(rfm_segment),
                recency_days = VALUES(recency_days),
                total_purchases = VALUES(total_purchases),
                total_amount = VALUES(total_amount),
                updated_at = VALUES(updated_at)
            """;
        
        jdbcTemplate.update(sql);
        log.info("RFM segmentation completed using aggregate table");
    }
    
    
    public void performDemographicSegmentation() {
        String sql = """
            INSERT INTO user_segments 
                (user_id, demographic_segment, updated_at)
            SELECT 
                p.user_id,
                CONCAT(
                    CASE 
                        WHEN p.age < 30 THEN 'Young'
                        WHEN p.age < 50 THEN 'Middle'
                        ELSE 'Senior'
                    END, '_',
                    p.gender, '_',
                    p.income_band
                ) as demographic_segment,
                NOW() as updated_at
            FROM user_profile p
            ON DUPLICATE KEY UPDATE 
                demographic_segment = VALUES(demographic_segment),
                updated_at = VALUES(updated_at)
            """;
        
        jdbcTemplate.update(sql);
        log.info("Demographic segmentation completed");
    }
    
   
    public UserSegment getUserSegment(String userId) {
        String sql = """
            SELECT 
                user_id, 
                activity_segment,
                rfm_segment,
                demographic_segment,
                total_purchases, 
                total_amount, 
                last_purchase_date, 
                updated_at
            FROM user_segments 
            WHERE user_id = ?
            """;
        
        List<UserSegment> results = jdbcTemplate.query(sql, userSegmentRowMapper(), userId);
        
        if (results.isEmpty()) {
            log.debug("No segment found for user: {}", userId);
            return null;
        }
        
        return results.get(0);
    }
    
   
    public List<UserSegment> getAllUserSegments(String activitySegment, String rfmSegment, 
                                                 Integer minPurchases, Integer limit) {
        StringBuilder sql = new StringBuilder("""
            SELECT 
                user_id, 
                activity_segment,
                rfm_segment,
                demographic_segment,
                total_purchases, 
                total_amount, 
                last_purchase_date, 
                updated_at
            FROM user_segments 
            WHERE 1=1
            """);
        
        if (activitySegment != null && !activitySegment.isEmpty()) {
            sql.append(" AND activity_segment = '").append(activitySegment).append("'");
        }
        
        if (rfmSegment != null && !rfmSegment.isEmpty()) {
            sql.append(" AND rfm_segment LIKE '%").append(rfmSegment).append("%'");
        }
        
        if (minPurchases != null) {
            sql.append(" AND total_purchases >= ").append(minPurchases);
        }
        
        sql.append(" ORDER BY total_amount DESC");
        
        if (limit != null && limit > 0) {
            sql.append(" LIMIT ").append(limit);
        }
        
        return jdbcTemplate.query(sql.toString(), userSegmentRowMapper());
    }
    
  
    public List<UserSegment> getTopUsersBySpending(int limit) {
        String sql = """
            SELECT 
                m.user_id,
                s.activity_segment,
                s.rfm_segment,
                s.demographic_segment,
                m.total_purchases,
                m.total_amount,
                m.last_purchase_date,
                NOW() as updated_at
            FROM user_purchase_metrics m
            LEFT JOIN user_segments s ON m.user_id = s.user_id
            ORDER BY m.total_amount DESC
            LIMIT ?
            """;
        
        return jdbcTemplate.query(sql, userSegmentRowMapper(), limit);
    }
    
   
    public List<SegmentStats> getSegmentDistribution() {
        String sql = """
            SELECT 
                activity_segment,
                COUNT(*) as user_count,
                SUM(total_purchases) as total_purchases,
                SUM(total_amount) as total_amount,
                AVG(total_amount) as avg_amount
            FROM user_segments
            WHERE activity_segment IS NOT NULL
            GROUP BY activity_segment
            ORDER BY user_count DESC
            """;
        
        return jdbcTemplate.query(sql, segmentStatsRowMapper());
    }
    
    // ==================== ROW MAPPERS ====================
    
    private RowMapper<UserSegment> userSegmentRowMapper() {
        return (rs, rowNum) -> {
            UserSegment segment = new UserSegment();
            segment.setUserId(rs.getString("user_id"));
            
            String activitySegment = rs.getString("activity_segment");
            if (activitySegment != null) {
                segment.setSegment(UserSegment.Segment.valueOf(activitySegment));
            }
            
            segment.setRfmSegment(rs.getString("rfm_segment"));
            segment.setDemographicSegment(rs.getString("demographic_segment"));
            segment.setTotalPurchases(rs.getInt("total_purchases"));
            segment.setTotalAmount(rs.getBigDecimal("total_amount"));
            
            Timestamp lastPurchase = rs.getTimestamp("last_purchase_date");
            if (lastPurchase != null) {
                segment.setLastPurchaseDate(lastPurchase.toLocalDateTime());
            }
            
            Timestamp updatedAt = rs.getTimestamp("updated_at");
            if (updatedAt != null) {
                segment.setUpdatedAt(updatedAt.toLocalDateTime());
            }
            
            return segment;
        };
    }
    
    private RowMapper<SegmentStats> segmentStatsRowMapper() {
        return (rs, rowNum) -> new SegmentStats(
            rs.getString("activity_segment"),
            rs.getInt("user_count"),
            rs.getInt("total_purchases"),
            rs.getBigDecimal("total_amount"),
            rs.getBigDecimal("avg_amount")
        );
    }
    
    
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class SegmentStats {
        private String segment;
        private Integer userCount;
        private Integer totalPurchases;
        private java.math.BigDecimal totalAmount;
        private java.math.BigDecimal avgAmount;
    }
}
