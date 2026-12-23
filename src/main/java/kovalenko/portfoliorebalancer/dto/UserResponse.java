package kovalenko.portfoliorebalancer.dto;

import kovalenko.portfoliorebalancer.domain.AppUser;

public record UserResponse(Long id, String email, AppUser.Role role) {}
