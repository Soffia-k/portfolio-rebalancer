package kovalenko.portfoliorebalancer.events;

import kovalenko.portfoliorebalancer.config.KafkaConfig;
import kovalenko.portfoliorebalancer.domain.Notification;
import kovalenko.portfoliorebalancer.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class NotificationListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);

    private final NotificationRepository notifications;

    public NotificationListener(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @KafkaListener(topics = KafkaConfig.PORTFOLIO_EVENTS)
    @Transactional
    public void on(PortfolioCreated event) {
        log.info("Event {} received", event.eventId());
        // Учебное правило для проверки повторов и Dead Letter Topic
        if (event.userEmail().endsWith("@fail.test")) {
            throw new IllegalStateException("Simulated failure for " + event.eventId());
        }
        if (notifications.existsByEventId(event.eventId())) {
            log.info("Event {} is a duplicate, skipped", event.eventId());
            return;
        }
        notifications.save(new Notification(event.eventId(), event.userEmail(),
                "Portfolio \"" + event.portfolioName() + "\" created"));
    }
}
