package kovalenko.portfoliorebalancer;

import kovalenko.portfoliorebalancer.domain.Instrument;
import kovalenko.portfoliorebalancer.dto.InstrumentCreateRequest;
import kovalenko.portfoliorebalancer.dto.InstrumentUpdateRequest;
import kovalenko.portfoliorebalancer.exception.NotFoundException;
import kovalenko.portfoliorebalancer.service.InstrumentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Import(ContainersConfig.class)
class CacheIT {

    @Autowired InstrumentService instrumentService;
    @Autowired StringRedisTemplate redis;

    @Test
    void instrumentIsCachedAsJsonWithTtl() {
        Long id = createInstrument();

        var first = instrumentService.findById(id);

        String cached = redis.opsForValue().get("instruments::" + id);
        assertTrue(cached != null && cached.startsWith("{") && cached.contains("\"name\":\"Old\""), cached);
        Long ttl = redis.getExpire("instruments::" + id);
        assertTrue(ttl > 0 && ttl <= 600, "ttl=" + ttl);
        assertEquals(first, instrumentService.findById(id));
    }

    @Test
    void updateAndDeleteEvictCache() {
        Long id = createInstrument();
        instrumentService.findById(id);

        instrumentService.update(id, new InstrumentUpdateRequest(null, "New", null));
        assertNull(redis.opsForValue().get("instruments::" + id));
        assertEquals("New", instrumentService.findById(id).name());

        instrumentService.delete(id);
        assertThrows(NotFoundException.class, () -> instrumentService.findById(id));
    }

    private Long createInstrument() {
        String ticker = UUID.randomUUID().toString().substring(0, 8);
        return instrumentService.create(new InstrumentCreateRequest(ticker, "Old", Instrument.Type.STOCK)).id();
    }
}
