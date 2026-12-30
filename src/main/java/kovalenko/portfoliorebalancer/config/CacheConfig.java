package kovalenko.portfoliorebalancer.config;

import kovalenko.portfoliorebalancer.dto.InstrumentResponse;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String INSTRUMENTS = "instruments";

    @Bean
    RedisCacheManagerBuilderCustomizer jsonInstrumentCache(RedisConnectionFactory connectionFactory) {
        // Spring Data Redis 4.2 + Lettuce пишет в кеш асинхронно по умолчанию: put/evict могут стать видимыми
        // с задержкой. Нужны немедленные записи, чтобы после update/delete не читать устаревшее значение.
        return builder -> builder
                .cacheWriter(RedisCacheWriter.create(connectionFactory, c -> c.immediateWrites()))
                .transactionAware()
                .withCacheConfiguration(INSTRUMENTS, builder.cacheDefaults().serializeValuesWith(
                        SerializationPair.fromSerializer(
                                new JacksonJsonRedisSerializer<>(InstrumentResponse.class))));
    }
}
