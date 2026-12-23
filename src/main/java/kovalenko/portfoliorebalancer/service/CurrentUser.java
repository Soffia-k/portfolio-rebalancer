package kovalenko.portfoliorebalancer.service;

import kovalenko.portfoliorebalancer.domain.Investor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

public record CurrentUser(String email, boolean admin) {

    public static CurrentUser from(Authentication auth) {
        boolean admin = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return new CurrentUser(auth.getName(), admin);
    }

    public void requireAccessTo(Investor investor) {
        boolean owner = investor.getOwner() != null && investor.getOwner().getEmail().equals(email);
        if (!admin && !owner) {
            throw new AccessDeniedException("Investor belongs to another user");
        }
    }
}
