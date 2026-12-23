package kovalenko.portfoliorebalancer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import kovalenko.portfoliorebalancer.domain.Portfolio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {

    @EntityGraph(attributePaths = "investor")
    Page<Portfolio> findByInvestorId(Long investorId, Pageable pageable);

    @EntityGraph(attributePaths = "investor")
    Page<Portfolio> findByInvestorOwnerEmail(String email, Pageable pageable);

    boolean existsByInvestorId(Long investorId);
}