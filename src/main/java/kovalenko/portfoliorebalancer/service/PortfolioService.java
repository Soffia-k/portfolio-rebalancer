package kovalenko.portfoliorebalancer.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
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
import kovalenko.portfoliorebalancer.events.PortfolioCreated;
import kovalenko.portfoliorebalancer.exception.NotFoundException;
import kovalenko.portfoliorebalancer.repository.InvestorRepository;
import kovalenko.portfoliorebalancer.repository.PortfolioRepository;

@Service
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;
    private static final Logger log = LoggerFactory.getLogger(PortfolioService.class);

    private final InvestorRepository investorRepository;
    private final PaginationPolicy paginationPolicy;
    private final ApplicationEventPublisher events;

    public PortfolioService(PortfolioRepository portfolioRepository,
                            InvestorRepository investorRepository,
                            PaginationPolicy paginationPolicy,
                            ApplicationEventPublisher events) {
        this.portfolioRepository = portfolioRepository;
        this.investorRepository = investorRepository;
        this.paginationPolicy = paginationPolicy;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResponse<PortfolioResponse> findAll(Pageable pageable, CurrentUser user) {
        if (!user.admin()) {
            return findByOwner(user.email(), pageable);
        }
        Page<Portfolio> page = portfolioRepository.findAll(paginationPolicy.apply(pageable));
        return PageResponse.from(page, this::toResponse);
    }

    @Transactional(readOnly = true)
    public PageResponse<PortfolioResponse> findByOwner(String email, Pageable pageable) {
        return PageResponse.from(
                portfolioRepository.findByInvestorOwnerEmail(email, paginationPolicy.apply(pageable)),
                this::toResponse);
    }

    @Transactional(readOnly = true)
    public PageResponse<PortfolioResponse> findByInvestorId(Long investorId, Pageable pageable, CurrentUser user) {
        Investor investor = investorRepository.findById(investorId)
                .orElseThrow(() -> new NotFoundException("Investor " + investorId + " not found"));
        user.requireAccessTo(investor);
        return PageResponse.from(portfolioRepository.findByInvestorId(investorId, paginationPolicy.apply(pageable)), this::toResponse);
    }

    @Transactional(readOnly = true)
    public PortfolioResponse findById(Long id, CurrentUser user) {
        Portfolio portfolio = portfolioRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Portfolio " + id + " not found"));
        user.requireAccessTo(portfolio.getInvestor());
        return toResponse(portfolio);
    }

    @Transactional
    public PortfolioResponse create(PortfolioCreateRequest request, CurrentUser user) {
        Investor investor = investorRepository.findById(request.investorId())
                .orElseThrow(() -> new NotFoundException(
                        "Investor " + request.investorId() + " not found"));
        user.requireAccessTo(investor);
        Portfolio portfolio = new Portfolio(investor, request.name(), request.toleranceBand());
        Portfolio saved = portfolioRepository.save(portfolio);
        log.info("Portfolio {} created for investor {}", saved.getId(), request.investorId());
        events.publishEvent(PortfolioCreated.of(saved.getId(), investor.getId(), saved.getName(), user.email()));
        return toResponse(saved);
    }

    @Transactional
    public PortfolioResponse update(Long id, PortfolioUpdateRequest request, CurrentUser user) {
        Portfolio existing = portfolioRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Portfolio " + id + " not found"));
        user.requireAccessTo(existing.getInvestor());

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