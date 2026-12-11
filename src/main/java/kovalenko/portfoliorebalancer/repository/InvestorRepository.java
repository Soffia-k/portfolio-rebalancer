package kovalenko.portfoliorebalancer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import kovalenko.portfoliorebalancer.domain.Investor;

public interface InvestorRepository extends JpaRepository<Investor, Long> {
}