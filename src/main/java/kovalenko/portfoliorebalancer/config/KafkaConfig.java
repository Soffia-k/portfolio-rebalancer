package kovalenko.portfoliorebalancer.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    public static final String PORTFOLIO_EVENTS = "portfolio-events";
    public static final String PORTFOLIO_EVENTS_DLT = PORTFOLIO_EVENTS + ".DLT";

    @Bean
    NewTopic portfolioEvents() {
        return TopicBuilder.name(PORTFOLIO_EVENTS).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic portfolioEventsDlt() {
        return TopicBuilder.name(PORTFOLIO_EVENTS_DLT).partitions(3).replicas(1).build();
    }

    // Первая попытка + 2 повтора с паузой 1 с = 3 попытки, затем сообщение уходит в .DLT
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaOperations<?, ?> template) {
        var recoverer = new DeadLetterPublishingRecoverer(template,
                (record, ex) -> new TopicPartition(PORTFOLIO_EVENTS_DLT, record.partition()));
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2));
    }
}
