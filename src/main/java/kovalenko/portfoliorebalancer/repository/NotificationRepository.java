package kovalenko.portfoliorebalancer.repository;

import kovalenko.portfoliorebalancer.domain.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByEventId(UUID eventId);

    Page<Notification> findByRecipient(String recipient, Pageable pageable);
}
