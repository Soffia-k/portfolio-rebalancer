package kovalenko.portfoliorebalancer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import kovalenko.portfoliorebalancer.domain.Instrument;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InstrumentRepository extends JpaRepository<Instrument, Long> {

    Page<Instrument> findByType(Instrument.Type type, Pageable pageable);

    boolean existsByTickerIgnoreCase(String ticker);
}