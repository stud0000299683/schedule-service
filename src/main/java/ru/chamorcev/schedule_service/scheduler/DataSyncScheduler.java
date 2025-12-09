package ru.chamorcev.schedule_service.scheduler;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import ru.chamorcev.schedule_service.model.UserEvent;

import java.util.Arrays;
import java.util.List;

@Component
@AllArgsConstructor
@Slf4j  // Добавляем логирование
public class DataSyncScheduler {

    private final RestTemplate restTemplate;

    // Конфигурация URL (можно будет потом вынести в properties)
    private static final String DATA_SERVICE_URL = "http://localhost:8083/events";
    private static final String REPORT_SERVICE_URL = "http://localhost:8084/api/events";

    @Scheduled(cron = "*/30 * * * * *")  //
    public void syncData() {
        log.info("Начинаем синхронизацию");

        try {
            // Получаем данные из data-service
            log.info("Получаем события из data-service: {}", DATA_SERVICE_URL);

            ResponseEntity<UserEvent[]> response = restTemplate.getForEntity(
                    DATA_SERVICE_URL,
                    UserEvent[].class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                List<UserEvent> events = Arrays.asList(response.getBody());
                log.info("Получено {} событий из data-service", events.size());

                if (!events.isEmpty()) {
                    // Отправляем данные в report-service
                    log.info("Отправляем события в report-service: {}", REPORT_SERVICE_URL);

                    ResponseEntity<Void> postResponse = restTemplate.postForEntity(
                            REPORT_SERVICE_URL,
                            events,
                            Void.class
                    );

                    if (postResponse.getStatusCode().is2xxSuccessful()) {
                        log.info("Успешно отправлено {} событий в report-service", events.size());
                    } else {
                        log.error("Ошибка при отправке в report-service: {}", postResponse.getStatusCode());
                    }
                } else {
                    log.info("Нет событий для отправки");
                }
            } else {
                log.error("Ошибка при получении данных из data-service: {}", response.getStatusCode());
            }

        } catch (RestClientException e) {
            log.error("Ошибка сети при синхронизации: {}", e.getMessage());
            if (log.isDebugEnabled()) {
                e.printStackTrace();
            }
        } catch (Exception e) {
            log.error("Неожиданная ошибка: {}", e.getMessage());
            if (log.isDebugEnabled()) {
                e.printStackTrace();
            }
        }

        log.info("Cинхронизация завершена");
    }
}