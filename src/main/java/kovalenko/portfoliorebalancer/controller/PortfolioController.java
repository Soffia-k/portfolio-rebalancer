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
            @ParameterObject Pageable pageable,
            Authentication auth) {
        CurrentUser user = CurrentUser.from(auth);
        return investorId == null
                ? portfolioService.findAll(pageable, user)
                : portfolioService.findByInvestorId(investorId, pageable, user);
    }

    @GetMapping("/{id}")
    public PortfolioResponse getById(@PathVariable Long id, Authentication auth) {
        return portfolioService.findById(id, CurrentUser.from(auth));
    }

    @PostMapping
    public ResponseEntity<PortfolioResponse> create(@Valid @RequestBody PortfolioCreateRequest request,
                                                    Authentication auth) {
        PortfolioResponse created = portfolioService.create(request, CurrentUser.from(auth));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PatchMapping("/{id}")
    public PortfolioResponse update(@PathVariable Long id,
                                    @Valid @RequestBody PortfolioUpdateRequest request,
                                    Authentication auth) {
        return portfolioService.update(id, request, CurrentUser.from(auth));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        portfolioService.delete(id);
    }
}