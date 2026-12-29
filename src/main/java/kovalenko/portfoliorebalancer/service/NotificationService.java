package kovalenko.portfoliorebalancer.service;

import kovalenko.portfoliorebalancer.config.PaginationPolicy;
import kovalenko.portfoliorebalancer.domain.Notification;
import kovalenko.portfoliorebalancer.dto.NotificationResponse;
import kovalenko.portfoliorebalancer.dto.PageResponse;
import kovalenko.portfoliorebalancer.repository.NotificationRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final PaginationPolicy paginationPolicy;

    public NotificationService(NotificationRepository notificationRepository, PaginationPolicy paginationPolicy) {
        this.notificationRepository = notificationRepository;
        this.paginationPolicy = paginationPolicy;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> findByRecipient(String email, Pageable pageable) {
        return PageResponse.from(
                notificationRepository.findByRecipient(email, paginationPolicy.apply(pageable)),
                this::toResponse);
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getText(), notification.getCreatedAt());
    }
}
