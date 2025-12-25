package ru.fedotov.schedule_service.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import ru.fedotov.schedule_service.model.UserEvent;

import java.util.List;

@Component
public class ReportServiceClient {

    private static final Logger log = LoggerFactory.getLogger(ReportServiceClient.class);

    private final RestTemplate restTemplate;
    private final String reportServiceUrl;
    private final String healthUrl;

    public ReportServiceClient(
            @Qualifier("reportServiceRestTemplate") RestTemplate restTemplate,
            @Value("${services.report.url}") String reportServiceUrl,
            @Value("${services.report.health-url}") String healthUrl) {
        this.restTemplate = restTemplate;
        this.reportServiceUrl = reportServiceUrl;
        this.healthUrl = healthUrl;
    }

    /**
     * Отправка событий в report-service (ClickHouse)
     */
    public boolean sendEvents(List<UserEvent> events) {
        if (events == null || events.isEmpty()) {
            log.warn("Нет событий для отправки в report-service");
            return true;
        }

        try {
            log.info("Отправка {} событий в report-service", events.size());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<List<UserEvent>> request = new HttpEntity<>(events, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(
                    reportServiceUrl,
                    request,
                    String.class
            );

            boolean success = response.getStatusCode().is2xxSuccessful();
            if (success) {
                log.info("Успешно отправлено в report-service: {}", response.getBody());
            } else {
                log.error("Ошибка при отправке в report-service: {}", response.getStatusCode());
            }

            return success;

        } catch (Exception e) {
            log.error("Ошибка при отправке данных в report-service: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Проверка доступности report-service
     */
    public boolean isAvailable() {
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(healthUrl, String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.warn("Report-service недоступен: {}", e.getMessage());
            return false;
        }
    }
}
