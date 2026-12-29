package kovalenko.portfoliorebalancer.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import kovalenko.portfoliorebalancer.domain.AppUser;
import kovalenko.portfoliorebalancer.domain.Investor;
import kovalenko.portfoliorebalancer.dto.InvestorCreateRequest;
import kovalenko.portfoliorebalancer.domain.Portfolio;
import kovalenko.portfoliorebalancer.dto.InvestorResponse;
import kovalenko.portfoliorebalancer.dto.InvestorWithPortfolioRequest;
import kovalenko.portfoliorebalancer.dto.InvestorWithPortfolioResponse;
import kovalenko.portfoliorebalancer.dto.PortfolioResponse;
import kovalenko.portfoliorebalancer.dto.InvestorUpdateRequest;
import kovalenko.portfoliorebalancer.config.PaginationPolicy;
import kovalenko.portfoliorebalancer.dto.PageResponse;
import kovalenko.portfoliorebalancer.events.PortfolioCreated;
import kovalenko.portfoliorebalancer.exception.BusinessRuleException;
import kovalenko.portfoliorebalancer.exception.NotFoundException;
import kovalenko.portfoliorebalancer.repository.AppUserRepository;
import kovalenko.portfoliorebalancer.repository.InvestorRepository;
import kovalenko.portfoliorebalancer.repository.PortfolioRepository;

@Service
public class InvestorService {

    private final InvestorRepository investorRepository;
    private static final Logger log = LoggerFactory.getLogger(InvestorService.class);

    private final PortfolioRepository portfolioRepository;
    private final AppUserRepository userRepository;
    private final PaginationPolicy paginationPolicy;
    private final ApplicationEventPublisher events;

    public InvestorService(InvestorRepository investorRepository,
                           PortfolioRepository portfolioRepository,
                           AppUserRepository userRepository,
                           PaginationPolicy paginationPolicy,
                           ApplicationEventPublisher events) {
        this.investorRepository = investorRepository;
        this.portfolioRepository = portfolioRepository;
        this.userRepository = userRepository;
        this.paginationPolicy = paginationPolicy;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResponse<InvestorResponse> findAll(Pageable pageable, CurrentUser user) {
        Pageable limited = paginationPolicy.apply(pageable);
        Page<Investor> page = user.admin()
                ? investorRepository.findAll(limited)
                : investorRepository.findByOwnerEmail(user.email(), limited);
        return PageResponse.from(page, this::toResponse);
    }

    @Transactional(readOnly = true)
    public InvestorResponse findById(Long id, CurrentUser user) {
        Investor investor = investorRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Investor " + id + " not found"));
        user.requireAccessTo(investor);
        return toResponse(investor);
    }

    @Transactional
    public InvestorResponse create(InvestorCreateRequest request, CurrentUser user) {
        Investor investor = new Investor(request.fullName(), findOwner(user));
        Investor saved = investorRepository.save(investor);
        log.info("Investor {} created", saved.getId());
        return toResponse(saved);
    }

    @Transactional
    public InvestorWithPortfolioResponse createWithPortfolio(InvestorWithPortfolioRequest request, CurrentUser user) {
        Investor investor = investorRepository.save(new Investor(request.fullName(), findOwner(user)));
        Portfolio portfolio = portfolioRepository.save(
                new Portfolio(investor, request.portfolioName(), request.toleranceBand()));
        log.info("Investor {} created with portfolio {}", investor.getId(), portfolio.getId());
        events.publishEvent(PortfolioCreated.of(
                portfolio.getId(), investor.getId(), portfolio.getName(), user.email()));
        return new InvestorWithPortfolioResponse(
                toResponse(investor),
                new PortfolioResponse(portfolio.getId(), investor.getId(),
                        portfolio.getName(), portfolio.getToleranceBand()));
    }

    @Transactional
    public InvestorResponse update(Long id, InvestorUpdateRequest request, CurrentUser user) {
        Investor existing = investorRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Investor " + id + " not found"));
        user.requireAccessTo(existing);

        if (request.fullName() != null) {
            existing.setFullName(request.fullName());
        }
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
        log.info("Investor {} deleted", id);
    }

    private AppUser findOwner(CurrentUser user) {
        return userRepository.findByEmail(user.email())
                .orElseThrow(() -> new NotFoundException("User " + user.email() + " not found"));
    }

    private InvestorResponse toResponse(Investor investor) {
        return new InvestorResponse(investor.getId(), investor.getFullName());
    }
}