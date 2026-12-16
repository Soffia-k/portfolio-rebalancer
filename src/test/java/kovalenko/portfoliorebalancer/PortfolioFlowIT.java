package kovalenko.portfoliorebalancer;

import kovalenko.portfoliorebalancer.domain.Instrument;
import kovalenko.portfoliorebalancer.dto.InstrumentCreateRequest;
import kovalenko.portfoliorebalancer.dto.InvestorWithPortfolioRequest;
import kovalenko.portfoliorebalancer.dto.InvestorWithPortfolioResponse;
import kovalenko.portfoliorebalancer.exception.BusinessRuleException;
import kovalenko.portfoliorebalancer.repository.InvestorRepository;
import kovalenko.portfoliorebalancer.repository.PortfolioRepository;
import kovalenko.portfoliorebalancer.service.InstrumentService;
import kovalenko.portfoliorebalancer.service.InvestorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class PortfolioFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired InvestorService investorService;
    @Autowired InstrumentService instrumentService;
    @Autowired InvestorRepository investors;
    @Autowired PortfolioRepository portfolios;

    @Test
    void createWithPortfolioSavesBothRows() {
        long investorsBefore = investors.count();
        long portfoliosBefore = portfolios.count();

        InvestorWithPortfolioResponse created = investorService.createWithPortfolio(
                new InvestorWithPortfolioRequest("Jane Roe", "Balanced", 4.0));

        assertEquals(created.investor().id(), created.portfolio().investorId());
        assertEquals(investorsBefore + 1, investors.count());
        assertEquals(portfoliosBefore + 1, portfolios.count());
    }

    @Test
    void createWithPortfolioRollsBackInvestorOnPortfolioError() {
        long investorsBefore = investors.count();
        long portfoliosBefore = portfolios.count();
        String tooLongName = "x".repeat(101); // portfolios.name varchar(100)

        assertThrows(DataIntegrityViolationException.class, () ->
                investorService.createWithPortfolio(
                        new InvestorWithPortfolioRequest("Rolled Back", tooLongName, 4.0)));

        assertEquals(investorsBefore, investors.count());
        assertEquals(portfoliosBefore, portfolios.count());
    }

    @Test
    void duplicateTickerIsRejected() {
        String ticker = UUID.randomUUID().toString().substring(0, 8);
        instrumentService.create(new InstrumentCreateRequest(ticker, "Test", Instrument.Type.STOCK));

        assertThrows(BusinessRuleException.class, () ->
                instrumentService.create(new InstrumentCreateRequest(ticker.toLowerCase(), "Test", Instrument.Type.STOCK)));
    }
}
