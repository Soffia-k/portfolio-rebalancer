package kovalenko.portfoliorebalancer.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import kovalenko.portfoliorebalancer.dto.*;
import kovalenko.portfoliorebalancer.service.InvestorService;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/investors")
public class InvestorController {

    private final InvestorService investorService;

    public InvestorController(InvestorService investorService) {
        this.investorService = investorService;
    }

    @GetMapping
    public PageResponse<InvestorResponse> getAll(
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return investorService.findAll(pageable);
    }

    @GetMapping("/{id}")
    public InvestorResponse getById(@PathVariable Long id) {
        return investorService.findById(id);
    }

    @PostMapping
    public ResponseEntity<InvestorResponse> create(@Valid @RequestBody InvestorCreateRequest request) {
        InvestorResponse created = investorService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/with-portfolio")
    public ResponseEntity<InvestorWithPortfolioResponse> createWithPortfolio(
            @Valid @RequestBody InvestorWithPortfolioRequest request) {
        InvestorWithPortfolioResponse created = investorService.createWithPortfolio(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/investors/{id}").buildAndExpand(created.investor().id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PatchMapping("/{id}")
    public InvestorResponse update(@PathVariable Long id,
                                   @Valid @RequestBody InvestorUpdateRequest request) {
        return investorService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        investorService.delete(id);
    }
}