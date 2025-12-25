package ru.fedotov.schedule_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling  // Включаем планировщик (статья javatodev)
@EnableAsync       // Включаем асинхронность (статья habr)
public class ScheduleServiceApplication {
	public static void main(String[] args) {
		SpringApplication.run(ScheduleServiceApplication.class, args);
	}
}