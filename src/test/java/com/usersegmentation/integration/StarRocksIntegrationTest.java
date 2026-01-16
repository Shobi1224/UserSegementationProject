package com.usersegmentation.integration;

import com.usersegmentation.repository.StarRocksRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@SpringBootTest
@Testcontainers
@DisplayName("StarRocks Integration Tests with TestContainers (MySQL)")
class StarRocksIntegrationTest {

    @Container
    static final MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("user_segmentation")
            .withUsername("root")
            .withPassword("password")
            .withReuse(true);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StarRocksRepository starRocksRepository;

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @BeforeEach
    void setUp() {
      
        jdbcTemplate.execute("""
            CREATE TABLE IF NOT EXISTS purchase_events (
                event_id VARCHAR(255) PRIMARY KEY,
                user_id VARCHAR(255) NOT NULL,
                purchase_id VARCHAR(255) NOT NULL,
                amount DECIMAL(10,2) NOT NULL,
                category VARCHAR(255),
                timestamp DATETIME NOT NULL,
                INDEX idx_user_id (user_id),
                INDEX idx_timestamp (timestamp)
            )
        """);

        jdbcTemplate.execute("""
            CREATE TABLE IF NOT EXISTS user_segments (
                user_id VARCHAR(255) PRIMARY KEY,
                activity_segment VARCHAR(50),
                rfm_segment VARCHAR(50),
                demographic_segment VARCHAR(50),
                updated_at DATETIME
            )
        """);


        jdbcTemplate.execute("DELETE FROM purchase_events");
        jdbcTemplate.execute("DELETE FROM user_segments");
    }

    @Test
    @DisplayName("Should establish database connection successfully")
    void shouldEstablishDatabaseConnectionSuccessfully() {
        
        Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);

        
        assertThat(result).isEqualTo(1);
    }

    @Test
    @DisplayName("Should insert purchase event into database")
    void shouldInsertPurchaseEventIntoDatabase() {
   
        jdbcTemplate.update("""
            INSERT INTO purchase_events (event_id, user_id, purchase_id, amount, category, timestamp)
            VALUES (?, ?, ?, ?, ?, NOW())
        """, "evt-001", "user-001", "purch-001", 299.99, "Electronics");


        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM purchase_events WHERE event_id = 'evt-001'",
                Integer.class
        );
        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("Should query purchase events by user ID")
    void shouldQueryPurchaseEventsByUserId() {
            jdbcTemplate.update("""
            INSERT INTO purchase_events (event_id, user_id, purchase_id, amount, category, timestamp)
            VALUES (?, ?, ?, ?, ?, NOW())
        """, "evt-002", "user-query", "purch-002", 150.00, "Books");

        jdbcTemplate.update("""
            INSERT INTO purchase_events (event_id, user_id, purchase_id, amount, category, timestamp)
            VALUES (?, ?, ?, ?, ?, NOW())
        """, "evt-003", "user-query", "purch-003", 200.00, "Books");

    
        List<Map<String, Object>> results = jdbcTemplate.queryForList(
                "SELECT * FROM purchase_events WHERE user_id = ? ORDER BY amount",
                "user-query"
        );

  
        assertThat(results).hasSize(2);
        assertThat(results.get(0).get("event_id")).isEqualTo("evt-002");
        assertThat(results.get(1).get("event_id")).isEqualTo("evt-003");
    }

    @Test
    @DisplayName("Should calculate aggregations for user segments")
    void shouldCalculateAggregationsForUserSegments() {
        
        jdbcTemplate.update("""
            INSERT INTO purchase_events (event_id, user_id, purchase_id, amount, category, timestamp)
            VALUES (?, ?, ?, ?, ?, DATE_SUB(NOW(), INTERVAL ? DAY))
        """, "evt-agg-001", "user-agg", "purch-001", 100.00, "Electronics", 1);

        jdbcTemplate.update("""
            INSERT INTO purchase_events (event_id, user_id, purchase_id, amount, category, timestamp)
            VALUES (?, ?, ?, ?, ?, DATE_SUB(NOW(), INTERVAL ? DAY))
        """, "evt-agg-002", "user-agg", "purch-002", 200.00, "Electronics", 5);

        jdbcTemplate.update("""
            INSERT INTO purchase_events (event_id, user_id, purchase_id, amount, category, timestamp)
            VALUES (?, ?, ?, ?, ?, DATE_SUB(NOW(), INTERVAL ? DAY))
        """, "evt-agg-003", "user-agg", "purch-003", 300.00, "Books", 10);

    
        Map<String, Object> result = jdbcTemplate.queryForMap("""
            SELECT 
                user_id,
                COUNT(*) as purchase_count,
                SUM(amount) as total_amount,
                AVG(amount) as avg_amount
            FROM purchase_events
            WHERE user_id = ?
                AND timestamp >= DATE_SUB(NOW(), INTERVAL 30 DAY)
            GROUP BY user_id
        """, "user-agg");

   
        assertThat(result.get("purchase_count")).isEqualTo(3L);
        assertThat(result.get("total_amount")).isNotNull();
    }

    @Test
    @DisplayName("Should perform activity segmentation without errors")
    void shouldPerformActivitySegmentationWithoutErrors() {

        jdbcTemplate.update("""
            INSERT INTO purchase_events (event_id, user_id, purchase_id, amount, category, timestamp)
            VALUES (?, ?, ?, ?, ?, NOW())
        """, "evt-seg-001", "user-seg-001", "purch-seg-001", 100.00, "Electronics");


        assertDoesNotThrow(() -> {
            starRocksRepository.performActivitySegmentation(10, 3);
        });
    }

    @Test
    @DisplayName("Should perform RFM segmentation without errors")
    void shouldPerformRFMSegmentationWithoutErrors() {

        assertDoesNotThrow(() -> {
            starRocksRepository.performRFMSegmentation();
        });
    }

    @Test
    @DisplayName("Should perform demographic segmentation without errors")
    void shouldPerformDemographicSegmentationWithoutErrors() {
       
        assertDoesNotThrow(() -> {
            starRocksRepository.performDemographicSegmentation();
        });
    }

    @Test
    @DisplayName("Should handle large batch inserts efficiently")
    void shouldHandleLargeBatchInsertsEfficiently() {
   
        int batchSize = 1000;

        long startTime = System.currentTimeMillis();
        
        for (int i = 0; i < batchSize; i++) {
            jdbcTemplate.update("""
                INSERT INTO purchase_events (event_id, user_id, purchase_id, amount, category, timestamp)
                VALUES (?, ?, ?, ?, ?, NOW())
            """, "evt-batch-" + i, "user-batch-" + (i % 100), "purch-batch-" + i, 
                100.00 + i, "Category-" + (i % 5));
        }
        
        long duration = System.currentTimeMillis() - startTime;

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM purchase_events WHERE event_id LIKE 'evt-batch-%'",
                Integer.class
        );
        
        assertThat(count).isEqualTo(batchSize);
        assertThat(duration).isLessThan(10000); // Should complete within 10 seconds
    }

    @Test
    @DisplayName("Should retrieve user segment information")
    void shouldRetrieveUserSegmentInformation() {
       
        jdbcTemplate.update("""
            INSERT INTO user_segments (user_id, activity_segment, rfm_segment, demographic_segment, updated_at)
            VALUES (?, ?, ?, ?, NOW())
        """, "user-segment-test", "Highly Active", "Champion", "High Value");

        Map<String, Object> result = jdbcTemplate.queryForMap(
                "SELECT * FROM user_segments WHERE user_id = ?",
                "user-segment-test"
        );

    
        assertThat(result.get("user_id")).isEqualTo("user-segment-test");
        assertThat(result.get("activity_segment")).isEqualTo("Highly Active");
        assertThat(result.get("rfm_segment")).isEqualTo("Champion");
        assertThat(result.get("demographic_segment")).isEqualTo("High Value");
    }
}
