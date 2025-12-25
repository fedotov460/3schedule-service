package ru.fedotov.schedule_service.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public class UserEvent {
    @JsonProperty("id")
    private Long id;

    @JsonProperty("eventType")
    private String eventType;

    @JsonProperty("eventTime")
    private LocalDateTime eventTime;

    @JsonProperty("userId")
    private String userId;

    @JsonProperty("details")
    private String details;

    // Конструкторы
    public UserEvent() {}

    public UserEvent(Long id, String eventType, LocalDateTime eventTime, String userId, String details) {
        this.id = id;
        this.eventType = eventType;
        this.eventTime = eventTime;
        this.userId = userId;
        this.details = details;
    }

    // Геттеры и сеттеры
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public LocalDateTime getEventTime() {
        return eventTime;
    }

    public void setEventTime(LocalDateTime eventTime) {
        this.eventTime = eventTime;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    // Метод для получения даты из eventTime
    public String getEventDate() {
        if (eventTime != null) {
            return eventTime.toLocalDate().toString(); // yyyy-MM-dd
        }
        return null;
    }

    // toString для удобства
    @Override
    public String toString() {
        return "UserEvent{" +
                "id=" + id +
                ", eventType='" + eventType + '\'' +
                ", eventTime=" + eventTime +
                ", userId='" + userId + '\'' +
                ", details='" + details + '\'' +
                '}';
    }
}
