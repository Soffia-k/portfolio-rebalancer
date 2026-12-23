package kovalenko.portfoliorebalancer.service;

import kovalenko.portfoliorebalancer.dto.StatsResponse;
import kovalenko.portfoliorebalancer.repository.AppUserRepository;
import kovalenko.portfoliorebalancer.repository.InstrumentRepository;
import kovalenko.portfoliorebalancer.repository.InvestorRepository;
import kovalenko.portfoliorebalancer.repository.PortfolioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StatsService {

    private final AppUserRepository users;
    private final InvestorRepository investors;
    private final PortfolioRepository portfolios;
    private final InstrumentRepository instruments;

    public StatsService(AppUserRepository users, InvestorRepository investors,
                        PortfolioRepository portfolios, InstrumentRepository instruments) {
        this.users = users;
        this.investors = investors;
        this.portfolios = portfolios;
        this.instruments = instruments;
    }

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        return new StatsResponse(users.count(), investors.count(), portfolios.count(), instruments.count());
    }
}
