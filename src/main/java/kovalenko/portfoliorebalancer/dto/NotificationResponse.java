package kovalenko.portfoliorebalancer.dto;

import java.time.Instant;

public record NotificationResponse(Long id, String text, Instant createdAt) {}
