package ru.fedotov.schedule_service.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import ru.fedotov.schedule_service.model.UserEvent;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DataServiceClient {

    private static final Logger log = LoggerFactory.getLogger(DataServiceClient.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String dataServiceUrl;
    private final String healthUrl;

    @Autowired
    public DataServiceClient(
            @Qualifier("dataServiceRestTemplate") RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${services.data.url}") String dataServiceUrl,
            @Value("${services.data.health-url}") String healthUrl) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.dataServiceUrl = dataServiceUrl;
        this.healthUrl = healthUrl;
    }

    /**
     * Получение всех событий из data-service
     */
    public List<UserEvent> getEvents() {
        try {
            log.info("Получение событий из data-service...");

            ResponseEntity<String> response = restTemplate.getForEntity(
                    dataServiceUrl,
                    String.class
            );

            String responseBody = response.getBody();
            log.debug("Получен ответ от data-service: {}", responseBody);

            // Парсим JSON ответ
            List<Map<String, Object>> rawEvents = objectMapper.readValue(
                    responseBody,
                    new TypeReference<List<Map<String, Object>>>() {}
            );

            log.info("Получено {} событий из data-service", rawEvents.size());

            // Преобразуем в объекты UserEvent
            return rawEvents.stream()
                    .map(this::mapToUserEvent)
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Ошибка при получении данных из data-service: {}", e.getMessage());
            throw new RuntimeException("Failed to fetch events from data-service", e);
        }
    }

    /**
     * Проверка доступности data-service
     */
    public boolean isAvailable() {
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(healthUrl, String.class);
            boolean available = response.getStatusCode().is2xxSuccessful();
            log.debug("Data-service доступен: {}", available);
            return available;
        } catch (Exception e) {
            log.warn("Data-service недоступен: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Преобразование Map в UserEvent
     */
    private UserEvent mapToUserEvent(Map<String, Object> rawEvent) {
        UserEvent event = new UserEvent();

        // Извлекаем значения с обработкой null
        String idStr = String.valueOf(rawEvent.get("id"));
        event.setId(Long.parseLong(idStr));
        event.setEventType((String) rawEvent.get("eventType"));
        event.setUserId((String) rawEvent.get("userId"));
        event.setDetails((String) rawEvent.get("details"));

        // Парсим дату
        String eventTimeStr = (String) rawEvent.get("eventTime");
        DateTimeFormatter formatter = DateTimeFormatter.ISO_DATE_TIME;
        event.setEventTime(LocalDateTime.parse(eventTimeStr, formatter));

        return event;
    }
}
