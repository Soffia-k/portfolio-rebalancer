package kovalenko.portfoliorebalancer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import kovalenko.portfoliorebalancer.domain.Portfolio;

import java.util.List;

public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {

    @EntityGraph(attributePaths = "investor")
    List<Portfolio> findByInvestorId(Long investorId);

    boolean existsByInvestorId(Long investorId);
}