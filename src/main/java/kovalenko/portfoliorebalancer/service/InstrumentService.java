package kovalenko.portfoliorebalancer.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import kovalenko.portfoliorebalancer.domain.Instrument;
import kovalenko.portfoliorebalancer.dto.InstrumentCreateRequest;
import kovalenko.portfoliorebalancer.dto.InstrumentResponse;
import kovalenko.portfoliorebalancer.dto.InstrumentUpdateRequest;
import kovalenko.portfoliorebalancer.config.CacheConfig;
import kovalenko.portfoliorebalancer.config.PaginationPolicy;
import kovalenko.portfoliorebalancer.dto.PageResponse;
import kovalenko.portfoliorebalancer.exception.BusinessRuleException;
import kovalenko.portfoliorebalancer.exception.NotFoundException;
import kovalenko.portfoliorebalancer.repository.InstrumentRepository;

@Service
public class InstrumentService {

    private static final Logger log = LoggerFactory.getLogger(InstrumentService.class);

    private final InstrumentRepository instrumentRepository;
    private final PaginationPolicy paginationPolicy;

    public InstrumentService(InstrumentRepository instrumentRepository,
                             PaginationPolicy paginationPolicy) {
        this.instrumentRepository = instrumentRepository;
        this.paginationPolicy = paginationPolicy;
    }

    @Transactional(readOnly = true)
    public PageResponse<InstrumentResponse> findAll(Pageable pageable) {
        Page<Instrument> page = instrumentRepository.findAll(paginationPolicy.apply(pageable));
        return PageResponse.from(page, this::toResponse);
    }

    @Transactional(readOnly = true)
    public PageResponse<InstrumentResponse> findByType(Instrument.Type type, Pageable pageable) {
        return PageResponse.from(instrumentRepository.findByType(type, paginationPolicy.apply(pageable)), this::toResponse);
    }

    @Cacheable(cacheNames = CacheConfig.INSTRUMENTS, key = "#id")
    @Transactional(readOnly = true)
    public InstrumentResponse findById(Long id) {
        Instrument instrument = instrumentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Instrument " + id + " not found"));
        return toResponse(instrument);
    }

    @Transactional
    public InstrumentResponse create(InstrumentCreateRequest request) {
        if (instrumentRepository.existsByTickerIgnoreCase(request.ticker())) {
            throw new BusinessRuleException("Instrument with ticker " + request.ticker() + " already exists");
        }
        Instrument instrument = new Instrument(request.ticker(), request.name(), request.type());
        Instrument saved = instrumentRepository.save(instrument);
        log.info("Instrument {} ({}) created", saved.getId(), saved.getTicker());
        return toResponse(saved);
    }

    @CacheEvict(cacheNames = CacheConfig.INSTRUMENTS, key = "#id")
    @Transactional
    public InstrumentResponse update(Long id, InstrumentUpdateRequest request) {
        Instrument existing = instrumentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Instrument " + id + " not found"));

        if (request.ticker() != null
                && !existing.getTicker().equalsIgnoreCase(request.ticker())
                && instrumentRepository.existsByTickerIgnoreCase(request.ticker())) {
            throw new BusinessRuleException("Instrument with ticker " + request.ticker() + " already exists");
        }
        if (request.ticker() != null) existing.setTicker(request.ticker());
        if (request.name() != null)   existing.setName(request.name());
        if (request.type() != null)   existing.setType(request.type());

        return toResponse(existing);
    }

    @CacheEvict(cacheNames = CacheConfig.INSTRUMENTS, key = "#id")
    @Transactional
    public void delete(Long id) {
        if (!instrumentRepository.existsById(id)) {
            throw new NotFoundException("Instrument " + id + " not found");
        }
        instrumentRepository.deleteById(id);
        log.info("Instrument {} deleted", id);
    }

    private InstrumentResponse toResponse(Instrument instrument) {
        return new InstrumentResponse(
                instrument.getId(),
                instrument.getTicker(),
                instrument.getName(),
                instrument.getType()
        );
    }
}