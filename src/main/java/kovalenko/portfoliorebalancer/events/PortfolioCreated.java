package kovalenko.portfoliorebalancer.events;

import java.time.Instant;
import java.util.UUID;

public record PortfolioCreated(UUID eventId, Long portfolioId, Long investorId, String portfolioName,
                               String userEmail, Instant occurredAt) {

    public static PortfolioCreated of(Long portfolioId, Long investorId, String portfolioName, String userEmail) {
        return new PortfolioCreated(UUID.randomUUID(), portfolioId, investorId, portfolioName, userEmail, Instant.now());
    }
}
