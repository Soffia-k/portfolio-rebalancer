package kovalenko.portfoliorebalancer.service;

import kovalenko.portfoliorebalancer.config.PaginationPolicy;
import kovalenko.portfoliorebalancer.config.PaginationProperties;
import kovalenko.portfoliorebalancer.domain.Investor;
import kovalenko.portfoliorebalancer.dto.InvestorCreateRequest;
import kovalenko.portfoliorebalancer.dto.InvestorResponse;
import kovalenko.portfoliorebalancer.exception.BusinessRuleException;
import kovalenko.portfoliorebalancer.exception.NotFoundException;
import kovalenko.portfoliorebalancer.repository.InvestorRepository;
import kovalenko.portfoliorebalancer.repository.PortfolioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvestorServiceTest {

    @Mock InvestorRepository investors;
    @Mock PortfolioRepository portfolios;

    InvestorService service;

    @BeforeEach
    void setUp() {
        service = new InvestorService(investors, portfolios,
                new PaginationPolicy(new PaginationProperties(20, 100)));
    }

    @Test
    void createSavesInvestor() {
        when(investors.save(any(Investor.class))).thenAnswer(inv -> inv.getArgument(0));

        InvestorResponse response = service.create(new InvestorCreateRequest("Jane Doe"));

        assertEquals("Jane Doe", response.fullName());
    }

    @Test
    void findByIdMissingThrowsNotFound() {
        when(investors.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.findById(1L));
    }

    @Test
    void deleteMissingInvestorThrowsNotFound() {
        when(investors.existsById(1L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> service.delete(1L));
        verify(investors, never()).deleteById(any());
    }

    @Test
    void deleteInvestorWithPortfoliosThrowsBusinessRule() {
        when(investors.existsById(1L)).thenReturn(true);
        when(portfolios.existsByInvestorId(1L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> service.delete(1L));
        verify(investors, never()).deleteById(any());
    }

    @Test
    void deleteInvestorWithoutPortfoliosDeletes() {
        when(investors.existsById(1L)).thenReturn(true);
        when(portfolios.existsByInvestorId(1L)).thenReturn(false);

        service.delete(1L);

        verify(investors).deleteById(1L);
    }
}
