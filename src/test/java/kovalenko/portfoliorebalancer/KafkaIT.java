package kovalenko.portfoliorebalancer;

import kovalenko.portfoliorebalancer.domain.AppUser;
import kovalenko.portfoliorebalancer.dto.InvestorWithPortfolioRequest;
import kovalenko.portfoliorebalancer.events.NotificationListener;
import kovalenko.portfoliorebalancer.events.PortfolioCreated;
import kovalenko.portfoliorebalancer.repository.AppUserRepository;
import kovalenko.portfoliorebalancer.repository.NotificationRepository;
import kovalenko.portfoliorebalancer.service.CurrentUser;
import kovalenko.portfoliorebalancer.service.InvestorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.UUID;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Import(ContainersConfig.class)
class KafkaIT {

    @Autowired InvestorService investorService;
    @Autowired NotificationListener listener;
    @Autowired NotificationRepository notifications;
    @Autowired AppUserRepository users;

    @Test
    void createdPortfolioProducesNotification() {
        String email = UUID.randomUUID() + "@example.com";
        users.save(new AppUser(email, "not-a-real-hash", AppUser.Role.USER));

        investorService.createWithPortfolio(
                new InvestorWithPortfolioRequest("Jane Roe", "Balanced", 4.0), new CurrentUser(email, false));

        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> assertEquals(1, countFor(email)));
    }

    @Test
    void repeatedEventIsSavedOnce() {
        String email = UUID.randomUUID() + "@example.com";
        PortfolioCreated event = PortfolioCreated.of(1L, 1L, "Balanced", email);

        listener.on(event);
        listener.on(event);

        assertEquals(1, countFor(email));
    }

    private long countFor(String email) {
        return notifications.findByRecipient(email, Pageable.ofSize(10)).getTotalElements();
    }
}
