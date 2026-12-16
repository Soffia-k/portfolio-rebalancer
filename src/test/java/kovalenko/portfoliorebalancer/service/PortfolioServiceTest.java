package kovalenko.portfoliorebalancer.service;

import kovalenko.portfoliorebalancer.config.PaginationPolicy;
import kovalenko.portfoliorebalancer.config.PaginationProperties;
import kovalenko.portfoliorebalancer.domain.Investor;
import kovalenko.portfoliorebalancer.domain.Portfolio;
import kovalenko.portfoliorebalancer.dto.PortfolioCreateRequest;
import kovalenko.portfoliorebalancer.dto.PortfolioResponse;
import kovalenko.portfoliorebalancer.dto.PortfolioUpdateRequest;
import kovalenko.portfoliorebalancer.exception.NotFoundException;
import kovalenko.portfoliorebalancer.repository.InvestorRepository;
import kovalenko.portfoliorebalancer.repository.PortfolioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceTest {

    @Mock PortfolioRepository portfolios;
    @Mock InvestorRepository investors;

    PortfolioService service;

    @BeforeEach
    void setUp() {
        service = new PortfolioService(portfolios, investors,
                new PaginationPolicy(new PaginationProperties(20, 100)));
    }

    @Test
    void createForMissingInvestorThrowsNotFound() {
        when(investors.findById(5L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> service.create(new PortfolioCreateRequest(5L, "Balanced", 4.0)));
        verify(portfolios, never()).save(any());
    }

    @Test
    void createSavesPortfolioForExistingInvestor() {
        when(investors.findById(1L)).thenReturn(Optional.of(new Investor("Jane Doe")));
        when(portfolios.save(any(Portfolio.class))).thenAnswer(inv -> inv.getArgument(0));

        PortfolioResponse response = service.create(new PortfolioCreateRequest(1L, "Balanced", 4.0));

        assertEquals("Balanced", response.name());
        assertEquals(4.0, response.toleranceBand());
    }

    @Test
    void updateChangesOnlyProvidedFields() {
        Portfolio existing = new Portfolio(new Investor("Jane Doe"), "Balanced", 4.0);
        when(portfolios.findById(1L)).thenReturn(Optional.of(existing));

        service.update(1L, new PortfolioUpdateRequest(null, 6.0));

        assertEquals("Balanced", existing.getName());
        assertEquals(6.0, existing.getToleranceBand());
    }

    @Test
    void findByInvestorIdMissingInvestorThrowsNotFound() {
        when(investors.existsById(9L)).thenReturn(false);

        assertThrows(NotFoundException.class,
                () -> service.findByInvestorId(9L, PageRequest.of(0, 20)));
        verify(portfolios, never()).findByInvestorId(any(), any());
    }

    @Test
    void deleteMissingPortfolioThrowsNotFound() {
        when(portfolios.existsById(3L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> service.delete(3L));
        verify(portfolios, never()).deleteById(any());
    }
}
