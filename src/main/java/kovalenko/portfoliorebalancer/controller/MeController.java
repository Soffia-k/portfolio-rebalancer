package kovalenko.portfoliorebalancer.controller;

import kovalenko.portfoliorebalancer.dto.NotificationResponse;
import kovalenko.portfoliorebalancer.dto.PageResponse;
import kovalenko.portfoliorebalancer.dto.PortfolioResponse;
import kovalenko.portfoliorebalancer.service.NotificationService;
import kovalenko.portfoliorebalancer.service.PortfolioService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private final PortfolioService portfolioService;
    private final NotificationService notificationService;

    public MeController(PortfolioService portfolioService, NotificationService notificationService) {
        this.portfolioService = portfolioService;
        this.notificationService = notificationService;
    }

    @GetMapping("/portfolios")
    public PageResponse<PortfolioResponse> myPortfolios(@AuthenticationPrincipal Jwt jwt,
                                                        @ParameterObject Pageable pageable) {
        return portfolioService.findByOwner(jwt.getSubject(), pageable);
    }

    @GetMapping("/notifications")
    public PageResponse<NotificationResponse> myNotifications(@AuthenticationPrincipal Jwt jwt,
                                                              @ParameterObject Pageable pageable) {
        return notificationService.findByRecipient(jwt.getSubject(), pageable);
    }
}
