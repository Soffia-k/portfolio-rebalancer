package kovalenko.portfoliorebalancer.controller;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import kovalenko.portfoliorebalancer.dto.*;
import kovalenko.portfoliorebalancer.service.CurrentUser;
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
            @ParameterObject Pageable pageable, Authentication auth) {
        return investorService.findAll(pageable, CurrentUser.from(auth));
    }

    @GetMapping("/{id}")
    public InvestorResponse getById(@PathVariable Long id, Authentication auth) {
        return investorService.findById(id, CurrentUser.from(auth));
    }

    @PostMapping
    public ResponseEntity<InvestorResponse> create(@Valid @RequestBody InvestorCreateRequest request,
                                                   Authentication auth) {
        InvestorResponse created = investorService.create(request, CurrentUser.from(auth));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/with-portfolio")
    public ResponseEntity<InvestorWithPortfolioResponse> createWithPortfolio(
            @Valid @RequestBody InvestorWithPortfolioRequest request, Authentication auth) {
        InvestorWithPortfolioResponse created = investorService.createWithPortfolio(request, CurrentUser.from(auth));
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/investors/{id}").buildAndExpand(created.investor().id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PatchMapping("/{id}")
    public InvestorResponse update(@PathVariable Long id,
                                   @Valid @RequestBody InvestorUpdateRequest request,
                                   Authentication auth) {
        return investorService.update(id, request, CurrentUser.from(auth));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        investorService.delete(id);
    }
}