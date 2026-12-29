package kovalenko.portfoliorebalancer.events;

import kovalenko.portfoliorebalancer.config.KafkaConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PortfolioEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PortfolioEventPublisher.class);

    private final KafkaTemplate<String, PortfolioCreated> kafka;

    public PortfolioEventPublisher(KafkaTemplate<String, PortfolioCreated> kafka) {
        this.kafka = kafka;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(PortfolioCreated event) {
        try {
            kafka.send(KafkaConfig.PORTFOLIO_EVENTS, event.investorId().toString(), event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) logFailure(event, ex);
                    });
        } catch (RuntimeException ex) {
            logFailure(event, ex);
        }
    }

    private void logFailure(PortfolioCreated event, Throwable ex) {
        log.error("Event {} was not sent to Kafka", event.eventId(), ex);
    }
}
