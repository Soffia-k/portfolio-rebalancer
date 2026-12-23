package kovalenko.portfoliorebalancer.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}
