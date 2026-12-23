package kovalenko.portfoliorebalancer.config;

import kovalenko.portfoliorebalancer.dto.InstrumentResponse;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String INSTRUMENTS = "instruments";

    @Bean
    RedisCacheManagerBuilderCustomizer jsonInstrumentCache() {
        return builder -> builder
                .transactionAware()
                .withCacheConfiguration(INSTRUMENTS, builder.cacheDefaults().serializeValuesWith(
                        SerializationPair.fromSerializer(
                                new JacksonJsonRedisSerializer<>(InstrumentResponse.class))));
    }
}
