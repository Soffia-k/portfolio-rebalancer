package kovalenko.portfoliorebalancer.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import kovalenko.portfoliorebalancer.domain.Investor;
import kovalenko.portfoliorebalancer.dto.InvestorCreateRequest;
import kovalenko.portfoliorebalancer.domain.Portfolio;
import kovalenko.portfoliorebalancer.dto.InvestorResponse;
import kovalenko.portfoliorebalancer.dto.InvestorWithPortfolioRequest;
import kovalenko.portfoliorebalancer.dto.InvestorWithPortfolioResponse;
import kovalenko.portfoliorebalancer.dto.PortfolioResponse;
import kovalenko.portfoliorebalancer.dto.InvestorUpdateRequest;
import kovalenko.portfoliorebalancer.dto.PageResponse;
import kovalenko.portfoliorebalancer.exception.BusinessRuleException;
import kovalenko.portfoliorebalancer.exception.NotFoundException;
import kovalenko.portfoliorebalancer.repository.InvestorRepository;
import kovalenko.portfoliorebalancer.repository.PortfolioRepository;

@Service
public class InvestorService {

    private final InvestorRepository investorRepository;
    private final PortfolioRepository portfolioRepository;

    public InvestorService(InvestorRepository investorRepository,
                           PortfolioRepository portfolioRepository) {
        this.investorRepository = investorRepository;
        this.portfolioRepository = portfolioRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<InvestorResponse> findAll(Pageable pageable) {
        Page<Investor> page = investorRepository.findAll(pageable);
        return PageResponse.from(page, this::toResponse);
    }

    @Transactional(readOnly = true)
    public InvestorResponse findById(Long id) {
        Investor investor = investorRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Investor " + id + " not found"));
        return toResponse(investor);
    }

    @Transactional
    public InvestorResponse create(InvestorCreateRequest request) {
        Investor investor = new Investor(request.fullName());
        Investor saved = investorRepository.save(investor);
        return toResponse(saved);
    }

    /** Одна транзакция, две таблицы: при ошибке на любом шаге откатываются и инвестор, и портфель. */
    @Transactional
    public InvestorWithPortfolioResponse createWithPortfolio(InvestorWithPortfolioRequest request) {
        Investor investor = investorRepository.save(new Investor(request.fullName()));
        Portfolio portfolio = portfolioRepository.save(
                new Portfolio(investor, request.portfolioName(), request.toleranceBand()));
        return new InvestorWithPortfolioResponse(
                toResponse(investor),
                new PortfolioResponse(portfolio.getId(), investor.getId(),
                        portfolio.getName(), portfolio.getToleranceBand()));
    }

    @Transactional
    public InvestorResponse update(Long id, InvestorUpdateRequest request) {
        Investor existing = investorRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Investor " + id + " not found"));

        if (request.fullName() != null) {
            existing.setFullName(request.fullName());
        }
        // dirty checking: Hibernate сам сделает UPDATE при commit
        return toResponse(existing);
    }

    @Transactional
    public void delete(Long id) {
        if (!investorRepository.existsById(id)) {
            throw new NotFoundException("Investor " + id + " not found");
        }
        if (portfolioRepository.existsByInvestorId(id)) {
            throw new BusinessRuleException(
                    "Cannot delete investor " + id + " because they have existing portfolios");
        }
        investorRepository.deleteById(id);
    }

    private InvestorResponse toResponse(Investor investor) {
        return new InvestorResponse(investor.getId(), investor.getFullName());
    }
}