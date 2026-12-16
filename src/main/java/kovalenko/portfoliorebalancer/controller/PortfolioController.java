package kovalenko.portfoliorebalancer.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import kovalenko.portfoliorebalancer.dto.*;
import kovalenko.portfoliorebalancer.service.PortfolioService;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/portfolios")
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GetMapping
    public PageResponse<PortfolioResponse> getAll(
            @RequestParam(required = false) Long investorId,
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return investorId == null
                ? portfolioService.findAll(pageable)
                : portfolioService.findByInvestorId(investorId, pageable);
    }

    @GetMapping("/{id}")
    public PortfolioResponse getById(@PathVariable Long id) {
        return portfolioService.findById(id);
    }

    @PostMapping
    public ResponseEntity<PortfolioResponse> create(@Valid @RequestBody PortfolioCreateRequest request) {
        PortfolioResponse created = portfolioService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PatchMapping("/{id}")
    public PortfolioResponse update(@PathVariable Long id,
                                    @Valid @RequestBody PortfolioUpdateRequest request) {
        return portfolioService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        portfolioService.delete(id);
    }
}