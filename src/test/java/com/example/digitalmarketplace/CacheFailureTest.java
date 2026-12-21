package com.example.digitalmarketplace;

import com.example.digitalmarketplace.config.CacheConfig;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.AbstractCacheInvoker;
import org.springframework.data.redis.RedisConnectionFailureException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CacheFailureTest extends AbstractCacheInvoker {
    @Test
    void treatsUnavailableRedisAsMissAndIgnoresFailedWrites() {
        setErrorHandler(new CacheConfig().errorHandler());
        Cache cache = mock(Cache.class);
        var offline = new RedisConnectionFailureException("offline");
        when(cache.get(1L)).thenThrow(offline);
        doThrow(offline).when(cache).put(1L, "data");
        doThrow(offline).when(cache).evict(1L);
        assertThat(doGet(cache, 1L)).isNull();
        doPut(cache, 1L, "data");
        doEvict(cache, 1L, false);
        verify(cache).evict(1L);
    }
}
