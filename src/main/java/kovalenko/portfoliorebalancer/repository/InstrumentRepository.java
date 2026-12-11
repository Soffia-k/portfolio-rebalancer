package kovalenko.portfoliorebalancer.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import kovalenko.portfoliorebalancer.domain.Instrument;

import java.util.List;

public interface InstrumentRepository extends JpaRepository<Instrument, Long> {

    List<Instrument> findByType(Instrument.Type type);

    boolean existsByTickerIgnoreCase(String ticker);
}