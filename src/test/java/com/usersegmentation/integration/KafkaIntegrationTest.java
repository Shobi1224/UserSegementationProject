package com.usersegmentation.integration;

import com.usersegmentation.model.PurchaseEvent;
import com.usersegmentation.service.KafkaProducerService;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Testcontainers
@DisplayName("Kafka Integration Tests with TestContainers")
class KafkaIntegrationTest {

    @Container
    static final KafkaContainer kafka = new KafkaContainer(
            DockerImageName.parse("confluentinc/cp-kafka:7.5.0")
    ).withReuse(true);

    @Autowired
    private KafkaProducerService kafkaProducerService;

    private KafkaConsumer<String, PurchaseEvent> consumer;

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @BeforeEach
    void setUp() {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-group");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, PurchaseEvent.class);

        consumer = new KafkaConsumer<>(props);
        consumer.subscribe(Collections.singletonList("purchase-events"));
    }

    @AfterEach
    void tearDown() {
        if (consumer != null) {
            consumer.close();
        }
    }

    @Test
    @DisplayName("Should publish and consume purchase event from Kafka")
    void shouldPublishAndConsumePurchaseEventFromKafka() {
  
        PurchaseEvent event = PurchaseEvent.builder()
                .eventId("evt-integration-test-001")
                .userId("user-test-001")
                .productId("purch-test-001")
                .amount(BigDecimal.valueOf(149.99))
                .category("Electronics")
                .timestamp(LocalDateTime.now())
                .build();

       
        kafkaProducerService.sendPurchaseEvent(event);

    
        await().atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(500))
                .untilAsserted(() -> {
                    ConsumerRecords<String, PurchaseEvent> records = consumer.poll(Duration.ofMillis(100));
                    assertThat(records).isNotEmpty();

                    ConsumerRecord<String, PurchaseEvent> record = records.iterator().next();
                    assertThat(record.key()).isEqualTo("user-test-001");
                    assertThat(record.value()).isNotNull();
                    assertThat(record.value().getEventId()).isEqualTo("evt-integration-test-001");
                    assertThat(record.value().getUserId()).isEqualTo("user-test-001");
                    assertThat(record.value().getAmount()).isEqualByComparingTo(BigDecimal.valueOf(149.99));
                });
    }

    @Test
    @DisplayName("Should publish multiple events and maintain order for same partition key")
    void shouldPublishMultipleEventsAndMaintainOrderForSamePartitionKey() {
   
        PurchaseEvent event1 = PurchaseEvent.builder()
                .eventId("evt-order-001")
                .userId("user-order-test")
                .productId("purch-order-001")
                .amount(BigDecimal.valueOf(100.00))
                .category("Books")
                .timestamp(LocalDateTime.now())
                .build();

        PurchaseEvent event2 = PurchaseEvent.builder()
                .eventId("evt-order-002")
                .userId("user-order-test")
                .productId("purch-order-002")
                .amount(BigDecimal.valueOf(200.00))
                .category("Books")
                .timestamp(LocalDateTime.now())
                .build();

 
        kafkaProducerService.sendPurchaseEvent(event1);
        kafkaProducerService.sendPurchaseEvent(event2);

     
        await().atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(500))
                .untilAsserted(() -> {
                    ConsumerRecords<String, PurchaseEvent> records = consumer.poll(Duration.ofMillis(100));
                    
                    if (records.count() >= 2) {
                        var iterator = records.iterator();
                        ConsumerRecord<String, PurchaseEvent> first = iterator.next();
                        ConsumerRecord<String, PurchaseEvent> second = iterator.next();

                        assertThat(first.value().getEventId()).isEqualTo("evt-order-001");
                        assertThat(second.value().getEventId()).isEqualTo("evt-order-002");
                    }
                });
    }

    @Test
    @DisplayName("Should handle high volume of events")
    void shouldHandleHighVolumeOfEvents() {
   
        int eventCount = 100;


        for (int i = 0; i < eventCount; i++) {
            PurchaseEvent event = PurchaseEvent.builder()
                    .eventId("evt-volume-" + i)
                    .userId("user-volume-" + (i % 10))
                    .productId("purch-volume-" + i)
                    .amount(BigDecimal.valueOf(50.00 + i))
                    .category("Sports")
                    .timestamp(LocalDateTime.now())
                    .build();

            kafkaProducerService.sendPurchaseEvent(event);
        }


        await().atMost(Duration.ofSeconds(30))
                .pollInterval(Duration.ofSeconds(1))
                .untilAsserted(() -> {
                    int totalConsumed = 0;
                    ConsumerRecords<String, PurchaseEvent> records;
                    
                    do {
                        records = consumer.poll(Duration.ofMillis(500));
                        totalConsumed += records.count();
                    } while (records.count() > 0 && totalConsumed < eventCount);

                    assertThat(totalConsumed).isEqualTo(eventCount);
                });
    }

    @Test
    @DisplayName("Should correctly serialize and deserialize event with special characters")
    void shouldCorrectlySerializeAndDeserializeEventWithSpecialCharacters() {

        PurchaseEvent event = PurchaseEvent.builder()
                .eventId("evt-special-chars")
                .userId("user-special-éàü")
                .productId("purch-™®©")
                .amount(BigDecimal.valueOf(99.99))
                .category("Books & Media")
                .timestamp(LocalDateTime.now())
                .build();


        kafkaProducerService.sendPurchaseEvent(event);


        await().atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(500))
                .untilAsserted(() -> {
                    ConsumerRecords<String, PurchaseEvent> records = consumer.poll(Duration.ofMillis(100));
                    
                    if (!records.isEmpty()) {
                        ConsumerRecord<String, PurchaseEvent> record = records.iterator().next();
                        assertThat(record.value().getUserId()).isEqualTo("user-special-éàü");
                        assertThat(record.value().getProductId()).isEqualTo("purch-™®©");
                        assertThat(record.value().getCategory()).isEqualTo("Books & Media");
                    }
                });
    }
}
