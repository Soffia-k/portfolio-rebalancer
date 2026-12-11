package kovalenko.portfoliorebalancer.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import kovalenko.portfoliorebalancer.domain.Instrument;
import kovalenko.portfoliorebalancer.dto.InstrumentCreateRequest;
import kovalenko.portfoliorebalancer.dto.InstrumentResponse;
import kovalenko.portfoliorebalancer.dto.InstrumentUpdateRequest;
import kovalenko.portfoliorebalancer.dto.PageResponse;
import kovalenko.portfoliorebalancer.exception.BusinessRuleException;
import kovalenko.portfoliorebalancer.exception.NotFoundException;
import kovalenko.portfoliorebalancer.repository.InstrumentRepository;

import java.util.List;

@Service
public class InstrumentService {

    private final InstrumentRepository instrumentRepository;

    public InstrumentService(InstrumentRepository instrumentRepository) {
        this.instrumentRepository = instrumentRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<InstrumentResponse> findAll(Pageable pageable) {
        Page<Instrument> page = instrumentRepository.findAll(pageable);
        return PageResponse.from(page, this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<InstrumentResponse> findByType(Instrument.Type type) {
        return instrumentRepository.findByType(type).stream()
                .map(this::toResponse)
                .toList();
    }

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
        return toResponse(saved);
    }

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

    @Transactional
    public void delete(Long id) {
        if (!instrumentRepository.existsById(id)) {
            throw new NotFoundException("Instrument " + id + " not found");
        }
        instrumentRepository.deleteById(id);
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