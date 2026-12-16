package kovalenko.portfoliorebalancer.service;

import kovalenko.portfoliorebalancer.config.PaginationPolicy;
import kovalenko.portfoliorebalancer.config.PaginationProperties;
import kovalenko.portfoliorebalancer.domain.Instrument;
import kovalenko.portfoliorebalancer.dto.InstrumentCreateRequest;
import kovalenko.portfoliorebalancer.dto.InstrumentUpdateRequest;
import kovalenko.portfoliorebalancer.exception.BusinessRuleException;
import kovalenko.portfoliorebalancer.exception.NotFoundException;
import kovalenko.portfoliorebalancer.repository.InstrumentRepository;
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
class InstrumentServiceTest {

    @Mock InstrumentRepository instruments;

    InstrumentService service;

    @BeforeEach
    void setUp() {
        service = new InstrumentService(instruments,
                new PaginationPolicy(new PaginationProperties(20, 100)));
    }

    @Test
    void createDuplicateTickerThrowsBusinessRule() {
        when(instruments.existsByTickerIgnoreCase("AAPL")).thenReturn(true);

        assertThrows(BusinessRuleException.class,
                () -> service.create(new InstrumentCreateRequest("AAPL", "Apple Inc.", Instrument.Type.STOCK)));
        verify(instruments, never()).save(any());
    }

    @Test
    void createSavesNewInstrument() {
        when(instruments.existsByTickerIgnoreCase("BND")).thenReturn(false);
        when(instruments.save(any(Instrument.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = service.create(new InstrumentCreateRequest("BND", "Vanguard Total Bond", Instrument.Type.BOND));

        assertEquals("BND", response.ticker());
        assertEquals(Instrument.Type.BOND, response.type());
    }

    @Test
    void updateToExistingTickerThrowsBusinessRule() {
        Instrument existing = new Instrument("MSFT", "Microsoft Corp.", Instrument.Type.STOCK);
        when(instruments.findById(1L)).thenReturn(Optional.of(existing));
        when(instruments.existsByTickerIgnoreCase("AAPL")).thenReturn(true);

        assertThrows(BusinessRuleException.class,
                () -> service.update(1L, new InstrumentUpdateRequest("AAPL", null, null)));
        assertEquals("MSFT", existing.getTicker());
    }

    @Test
    void findByIdMissingThrowsNotFound() {
        when(instruments.findById(7L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.findById(7L));
    }

    @Test
    void deleteMissingThrowsNotFound() {
        when(instruments.existsById(7L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> service.delete(7L));
        verify(instruments, never()).deleteById(any());
    }
}
