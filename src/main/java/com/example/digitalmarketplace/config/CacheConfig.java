package com.example.digitalmarketplace.config;

import com.example.digitalmarketplace.dto.response.*;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.*;
import org.springframework.data.redis.cache.*;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.*;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Configuration
@EnableCaching(order = 0)
public class CacheConfig implements CachingConfigurer {
    private static final Logger log = LoggerFactory.getLogger(CacheConfig.class);

    @Bean
    RedisCacheManager redisCacheManager(RedisConnectionFactory connection, ObjectMapper json,
            @Value("${marketplace.cache-prefix}") String prefix,
            @Value("${marketplace.cache-ttl}") Duration ttl) {
        var base = RedisCacheConfiguration.defaultCacheConfig()
                .prefixCacheNameWith(prefix + ":").entryTtl(ttl).disableCachingNullValues();
        var types = json.getTypeFactory();
        return RedisCacheManager.builder(connection)
                .withInitialCacheConfigurations(Map.of(
                        "product", typed(base, json, types.constructType(ProductResponse.class)),
                        "catalog", typed(base, json, types.constructCollectionType(List.class, ProductResponse.class)),
                        "access", typed(base, json, types.constructCollectionType(List.class, AccessResponse.class)),
                        "files", typed(base, json, types.constructCollectionType(List.class, FileMetadata.class))))
                .disableCreateOnMissingCache()
                .transactionAware()
                .build();
    }

    private RedisCacheConfiguration typed(RedisCacheConfiguration base, ObjectMapper json, JavaType type) {
        var serializer = new Jackson2JsonRedisSerializer<>(json, type);
        return base.serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            private void warn(Cache cache, RuntimeException exception) {
                log.warn("Cache {} unavailable: {}", cache.getName(), exception.getClass().getSimpleName());
            }

            public void handleCacheGetError(RuntimeException ex, Cache cache, Object key) {
                warn(cache, ex);
            }

            public void handleCachePutError(RuntimeException ex, Cache cache, Object key, Object value) {
                warn(cache, ex);
            }

            public void handleCacheEvictError(RuntimeException ex, Cache cache, Object key) {
                warn(cache, ex);
            }

            public void handleCacheClearError(RuntimeException ex, Cache cache) {
                warn(cache, ex);
            }
        };
    }
}
