package kovalenko.portfoliorebalancer.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import kovalenko.portfoliorebalancer.domain.Investor;
import kovalenko.portfoliorebalancer.domain.Portfolio;
import kovalenko.portfoliorebalancer.config.PaginationPolicy;
import kovalenko.portfoliorebalancer.dto.PageResponse;
import kovalenko.portfoliorebalancer.dto.PortfolioCreateRequest;
import kovalenko.portfoliorebalancer.dto.PortfolioResponse;
import kovalenko.portfoliorebalancer.dto.PortfolioUpdateRequest;
import kovalenko.portfoliorebalancer.exception.BusinessRuleException;
import kovalenko.portfoliorebalancer.exception.NotFoundException;
import kovalenko.portfoliorebalancer.repository.InvestorRepository;
import kovalenko.portfoliorebalancer.repository.PortfolioRepository;

@Service
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;
    private static final Logger log = LoggerFactory.getLogger(PortfolioService.class);

    private final InvestorRepository investorRepository;
    private final PaginationPolicy paginationPolicy;

    public PortfolioService(PortfolioRepository portfolioRepository,
                            InvestorRepository investorRepository,
                            PaginationPolicy paginationPolicy) {
        this.portfolioRepository = portfolioRepository;
        this.investorRepository = investorRepository;
        this.paginationPolicy = paginationPolicy;
    }

    @Transactional(readOnly = true)
    public PageResponse<PortfolioResponse> findAll(Pageable pageable) {
        Page<Portfolio> page = portfolioRepository.findAll(paginationPolicy.apply(pageable));
        return PageResponse.from(page, this::toResponse);
    }

    @Transactional(readOnly = true)
    public PageResponse<PortfolioResponse> findByInvestorId(Long investorId, Pageable pageable) {
        if (!investorRepository.existsById(investorId)) {
            throw new NotFoundException("Investor " + investorId + " not found");
        }
        return PageResponse.from(portfolioRepository.findByInvestorId(investorId, paginationPolicy.apply(pageable)), this::toResponse);
    }

    @Transactional(readOnly = true)
    public PortfolioResponse findById(Long id) {
        Portfolio portfolio = portfolioRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Portfolio " + id + " not found"));
        return toResponse(portfolio);
    }

    @Transactional
    public PortfolioResponse create(PortfolioCreateRequest request) {
        Investor investor = investorRepository.findById(request.investorId())
                .orElseThrow(() -> new NotFoundException(
                        "Investor " + request.investorId() + " not found"));
        Portfolio portfolio = new Portfolio(investor, request.name(), request.toleranceBand());
        Portfolio saved = portfolioRepository.save(portfolio);
        log.info("Portfolio {} created for investor {}", saved.getId(), request.investorId());
        return toResponse(saved);
    }

    @Transactional
    public PortfolioResponse update(Long id, PortfolioUpdateRequest request) {
        Portfolio existing = portfolioRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Portfolio " + id + " not found"));

        if (request.name() != null) {
            existing.setName(request.name());
        }
        if (request.toleranceBand() != null) {
            existing.setToleranceBand(request.toleranceBand());
        }
        return toResponse(existing);
    }

    @Transactional
    public void delete(Long id) {
        if (!portfolioRepository.existsById(id)) {
            throw new NotFoundException("Portfolio " + id + " not found");
        }
        portfolioRepository.deleteById(id);
        log.info("Portfolio {} deleted", id);
    }

    private PortfolioResponse toResponse(Portfolio portfolio) {
        return new PortfolioResponse(
                portfolio.getId(),
                portfolio.getInvestor().getId(),
                portfolio.getName(),
                portfolio.getToleranceBand()
        );
    }
}