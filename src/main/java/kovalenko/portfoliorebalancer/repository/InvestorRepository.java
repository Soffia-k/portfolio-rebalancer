package kovalenko.portfoliorebalancer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import kovalenko.portfoliorebalancer.domain.Investor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InvestorRepository extends JpaRepository<Investor, Long> {

    Page<Investor> findByOwnerEmail(String email, Pageable pageable);
}