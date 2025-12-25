package ru.fedotov.schedule_service.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.fedotov.schedule_service.client.DataServiceClient;
import ru.fedotov.schedule_service.client.ReportServiceClient;
import ru.fedotov.schedule_service.model.UserEvent;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class DataTransferScheduler {

    private static final Logger log = LoggerFactory.getLogger(DataTransferScheduler.class);

    private final DataServiceClient dataServiceClient;
    private final ReportServiceClient reportServiceClient;

    @Value("${scheduler.transfer.cron}")
    private String cronExpression;

    @Value("${scheduler.transfer.enabled}")
    private boolean schedulerEnabled;

    @Value("${scheduler.initial-delay-ms}")
    private long initialDelay;

    @Value("${scheduler.max-retries}")
    private int maxRetries;

    @Value("${scheduler.retry-delay-ms}")
    private long retryDelay;

    private final AtomicInteger executionCount = new AtomicInteger(0);
    private final AtomicInteger successCount = new AtomicInteger(0);
    private final AtomicInteger errorCount = new AtomicInteger(0);

    // Флаг для отслеживания первого запуска
    private volatile boolean firstRun = true;

    public DataTransferScheduler(DataServiceClient dataServiceClient,
                                 ReportServiceClient reportServiceClient) {
        this.dataServiceClient = dataServiceClient;
        this.reportServiceClient = reportServiceClient;
    }

    // Инициализация в методе
    private void initialize() {
        log.info("=== Инициализация планировщика перелива данных ===");
        log.info("Cron выражение: {}", cronExpression);
        log.info("Задержка перед первым запуском: {} мс", initialDelay);
        log.info("Планировщик включен: {}", schedulerEnabled);
        log.info("Максимальное количество попыток: {}", maxRetries);
        log.info("=== Планировщик готов к работе ===");
    }

    /**
     * Основная задача планировщика
     * Убрали initialDelayString из аннотации
     */
    @Async
    @Scheduled(cron = "${scheduler.transfer.cron}")
    public void transferData() {
        // Инициализация при первом запуске
        if (firstRun) {
            initialize();
            firstRun = false;

            // Ручная задержка для первого запуска
            if (initialDelay > 0) {
                log.info("Ожидание {} мс перед первым запуском...", initialDelay);
                sleep(initialDelay);
                log.info("Задержка завершена, начинаем выполнение...");
            }
        }

        if (!schedulerEnabled) {
            log.warn("Планировщик отключен в настройках");
            return;
        }

        int currentExecution = executionCount.incrementAndGet();
        log.info(">>> Запуск задачи #{} (время: {})", currentExecution, LocalDateTime.now());
        log.info("Cron: {}", cronExpression);

        try {
            // 1. Проверка доступности сервисов
            if (!checkServicesAvailability()) {
                errorCount.incrementAndGet();
                log.error("Сервисы недоступны, пропускаем выполнение");
                return;
            }

            // 2. Получение данных из PostgreSQL
            List<UserEvent> events = fetchDataWithRetry();

            if (events.isEmpty()) {
                log.info("Нет данных для перелива");
                successCount.incrementAndGet();
                return;
            }

            // 3. Отправка данных в ClickHouse
            boolean success = sendDataWithRetry(events);

            if (success) {
                successCount.incrementAndGet();
                log.info("<<< Задача #{} УСПЕШНО завершена. Перенесено {} событий",
                        currentExecution, events.size());
            } else {
                errorCount.incrementAndGet();
                log.error("<<< Задача #{} ЗАВЕРШЕНА С ОШИБКАМИ", currentExecution);
            }

            // 4. Статистика
            logStats();

        } catch (Exception e) {
            errorCount.incrementAndGet();
            log.error("<<< КРИТИЧЕСКАЯ ОШИБКА в задаче #{}: {}", currentExecution, e.getMessage(), e);
        }
    }

    private boolean checkServicesAvailability() {
        log.info("Проверка доступности сервисов...");

        boolean dataServiceAvailable = dataServiceClient.isAvailable();
        boolean reportServiceAvailable = reportServiceClient.isAvailable();

        if (!dataServiceAvailable) {
            log.error("Data-service (PostgreSQL) недоступен");
        }

        if (!reportServiceAvailable) {
            log.error("Report-service (ClickHouse) недоступен");
        }

        return dataServiceAvailable && reportServiceAvailable;
    }

    private List<UserEvent> fetchDataWithRetry() {
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                log.info("Попытка {} получить данные из data-service", attempt);
                return dataServiceClient.getEvents();
            } catch (Exception e) {
                if (attempt < maxRetries) {
                    log.warn("Ошибка при получении данных (попытка {}), повтор через {} мс: {}",
                            attempt, retryDelay, e.getMessage());
                    sleep(retryDelay);
                } else {
                    log.error("Не удалось получить данные после {} попыток", maxRetries);
                    throw e;
                }
            }
        }
        return List.of();
    }

    private boolean sendDataWithRetry(List<UserEvent> events) {
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            boolean success = reportServiceClient.sendEvents(events);
            if (success) {
                return true;
            }

            if (attempt < maxRetries) {
                log.warn("Ошибка при отправке данных (попытка {}), повтор через {} мс",
                        attempt, retryDelay);
                sleep(retryDelay);
            }
        }

        log.error("Не удалось отправить данные после {} попыток", maxRetries);
        return false;
    }

    private void logStats() {
        int total = executionCount.get();
        int success = successCount.get();
        int errors = errorCount.get();
        double successRate = total > 0 ? (success * 100.0 / total) : 0;

        log.info("=== СТАТИСТИКА ВЫПОЛНЕНИЯ ===");
        log.info("Всего запусков: {}", total);
        log.info("Успешных: {}", success);
        log.info("Ошибочных: {}", errors);
        log.info("Процент успеха: {:.2f}%", successRate);
        log.info("============================");
    }

    private void sleep(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Поток был прерван во время ожидания");
        }
    }

    @Scheduled(cron = "0 * * * * *")
    public void healthCheck() {
        log.debug("=== Health Check ===");
        log.debug("Data-service доступен: {}", dataServiceClient.isAvailable());
        log.debug("Report-service доступен: {}", reportServiceClient.isAvailable());
        log.debug("Выполнено задач: {}", executionCount.get());
        log.debug("====================");
    }
}