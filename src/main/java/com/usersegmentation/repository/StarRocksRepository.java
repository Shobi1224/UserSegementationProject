package com.usersegmentation.repository;

import com.usersegmentation.model.PurchaseEvent;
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
import java.util.Optional;

@Repository
@RequiredArgsConstructor
@Slf4j
public class StarRocksRepository {

    private final JdbcTemplate jdbcTemplate;

    // Insert purchase event
    public void insertPurchaseEvent(PurchaseEvent event) {
        String sql = "INSERT INTO purchase_events (event_id, user_id, purchase_id, amount, event_timestamp) " +
                     "VALUES (?, ?, ?, ?, ?)";
        
        jdbcTemplate.update(sql,
                event.getEventId(),
                event.getUserId(),
                event.getPurchaseId(),
                event.getAmount(),
                Timestamp.valueOf(event.getTimestamp()));
        
        log.debug("Inserted purchase event: {}", event.getEventId());
    }

    // Get user statistics for segmentation
    public List<UserStatistics> getUserStatistics(int lookbackDays) {
        String sql = """
            SELECT 
                user_id,
                COUNT(*) as total_purchases,
                SUM(amount) as total_amount,
                MAX(event_timestamp) as last_purchase_date
            FROM purchase_events
            WHERE event_timestamp >= DATE_SUB(NOW(), INTERVAL ? DAY)
            GROUP BY user_id
            """;
        
        return jdbcTemplate.query(sql, new UserStatisticsRowMapper(), lookbackDays);
    }

    // Upsert user segment
    public void upsertUserSegment(UserSegment userSegment) {
        String sql = """
            INSERT INTO user_segments 
                (user_id, segment, total_purchases, total_amount, last_purchase_date, updated_at)
            VALUES (?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                segment = VALUES(segment),
                total_purchases = VALUES(total_purchases),
                total_amount = VALUES(total_amount),
                last_purchase_date = VALUES(last_purchase_date),
                updated_at = VALUES(updated_at)
            """;
        
        jdbcTemplate.update(sql,
                userSegment.getUserId(),
                userSegment.getSegment().name(),
                userSegment.getTotalPurchases(),
                userSegment.getTotalAmount(),
                Timestamp.valueOf(userSegment.getLastPurchaseDate()),
                Timestamp.valueOf(userSegment.getUpdatedAt()));
        
        log.debug("Upserted user segment for user: {}, segment: {}", 
                userSegment.getUserId(), userSegment.getSegment());
    }

    // Get user segment by userId
    public Optional<UserSegment> getUserSegment(String userId) {
        String sql = "SELECT * FROM user_segments WHERE user_id = ?";
        
        try {
            UserSegment segment = jdbcTemplate.queryForObject(sql, new UserSegmentRowMapper(), userId);
            return Optional.ofNullable(segment);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    // Get all user segments
    public List<UserSegment> getAllUserSegments() {
        String sql = "SELECT * FROM user_segments ORDER BY total_amount DESC";
        return jdbcTemplate.query(sql, new UserSegmentRowMapper());
    }

    // Get segments by type
    public List<UserSegment> getSegmentsByType(UserSegment.SegmentType segmentType) {
        String sql = "SELECT * FROM user_segments WHERE segment = ? ORDER BY total_amount DESC";
        return jdbcTemplate.query(sql, new UserSegmentRowMapper(), segmentType.name());
    }

    // Inner class for user statistics
    public static class UserStatistics {
        private String userId;
        private Integer totalPurchases;
        private java.math.BigDecimal totalAmount;
        private LocalDateTime lastPurchaseDate;

        public UserStatistics(String userId, Integer totalPurchases, 
                            java.math.BigDecimal totalAmount, LocalDateTime lastPurchaseDate) {
            this.userId = userId;
            this.totalPurchases = totalPurchases;
            this.totalAmount = totalAmount;
            this.lastPurchaseDate = lastPurchaseDate;
        }

        public String getUserId() { return userId; }
        public Integer getTotalPurchases() { return totalPurchases; }
        public java.math.BigDecimal getTotalAmount() { return totalAmount; }
        public LocalDateTime getLastPurchaseDate() { return lastPurchaseDate; }
    }

    // Row Mappers
    private static class UserStatisticsRowMapper implements RowMapper<UserStatistics> {
        @Override
        public UserStatistics mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new UserStatistics(
                    rs.getString("user_id"),
                    rs.getInt("total_purchases"),
                    rs.getBigDecimal("total_amount"),
                    rs.getTimestamp("last_purchase_date").toLocalDateTime()
            );
        }
    }

    private static class UserSegmentRowMapper implements RowMapper<UserSegment> {
        @Override
        public UserSegment mapRow(ResultSet rs, int rowNum) throws SQLException {
            return UserSegment.builder()
                    .userId(rs.getString("user_id"))
                    .segment(UserSegment.SegmentType.valueOf(rs.getString("segment")))
                    .totalPurchases(rs.getInt("total_purchases"))
                    .totalAmount(rs.getBigDecimal("total_amount"))
                    .lastPurchaseDate(rs.getTimestamp("last_purchase_date").toLocalDateTime())
                    .updatedAt(rs.getTimestamp("updated_at").toLocalDateTime())
                    .build();
        }
    }
}
