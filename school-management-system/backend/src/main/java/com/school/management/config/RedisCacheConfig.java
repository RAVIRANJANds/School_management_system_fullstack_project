package com.school.management.config;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.management.dto.response.*;
import com.school.management.redis.CacheNames;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.List;

/**
 * Redis cache setup.
 *
 * @EnableCaching activates @Cacheable / @CachePut / @CacheEvict.
 * Spring Boot creates the RedisCacheManager from spring.data.redis.* settings;
 * here we only customise HOW values are stored:
 *  - as readable JSON (try: redis-cli GET "school:students::1")
 *  - with a TTL (time-to-live) per cache, so stale data expires automatically
 *  - each cache gets a serializer bound to its exact Java type, so reading the
 *    JSON back always produces the right record class.
 *
 * Connection settings (host/port/password) are NOT here - they belong in
 * application.yml, which you configure yourself.
 */
@Configuration
@EnableCaching
public class RedisCacheConfig implements CachingConfigurer {

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCacheCustomizer(ObjectMapper objectMapper) {
        // Copy of Spring's ObjectMapper: already knows Java 8 dates (LocalDate etc.)
        ObjectMapper mapper = objectMapper.copy();

        JavaType classList = mapper.getTypeFactory().constructCollectionType(List.class, SchoolClassResponse.class);
        JavaType subjectList = mapper.getTypeFactory().constructCollectionType(List.class, SubjectResponse.class);

        return builder -> builder
                // transactionAware: puts/evicts inside a @Transactional method are applied
                // only AFTER the commit, so a rollback never leaves the cache inconsistent
                .transactionAware()
                .withCacheConfiguration(CacheNames.STUDENTS,
                        config(mapper, mapper.constructType(StudentResponse.class), Duration.ofMinutes(30)))
                .withCacheConfiguration(CacheNames.BOOKS,
                        config(mapper, mapper.constructType(BookResponse.class), Duration.ofMinutes(30)))
                .withCacheConfiguration(CacheNames.CLASSES, config(mapper, classList, Duration.ofHours(1)))
                .withCacheConfiguration(CacheNames.SUBJECTS, config(mapper, subjectList, Duration.ofHours(1)))
                .withCacheConfiguration(CacheNames.DASHBOARD,
                        config(mapper, mapper.constructType(DashboardStatsResponse.class), Duration.ofMinutes(5)));
    }

    private RedisCacheConfiguration config(ObjectMapper mapper, JavaType type, Duration ttl) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .computePrefixWith(cacheName -> "school:" + cacheName + "::")
                .serializeKeysWith(SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(SerializationPair.fromSerializer(new Jackson2JsonRedisSerializer<>(mapper, type)));
    }

    /**
     * If Redis is down, log the error and fall back to the database instead of
     * failing the request. A cache must make the app faster, never break it.
     */
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler();
    }
}
