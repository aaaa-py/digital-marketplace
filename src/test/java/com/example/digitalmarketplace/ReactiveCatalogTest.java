package com.example.digitalmarketplace;

import com.example.digitalmarketplace.dto.response.ProductResponse;
import com.example.digitalmarketplace.service.CatalogService;
import com.example.digitalmarketplace.service.ReactiveCatalog;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.test.StepVerifier;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ReactiveCatalogTest extends IntegrationTest {
    @Test
    void catalogIsLazyAndRunsOffTheCallerThread() {
        var blocking = mock(CatalogService.class);
        var catalog = new ReactiveCatalog(blocking);
        var product = new ProductResponse(1L, "Song", "Live", "Music", BigDecimal.ONE, "1");
        Thread caller = Thread.currentThread();
        when(blocking.list()).thenAnswer(call -> {
            assertThat(Thread.currentThread()).isNotSameAs(caller);
            return List.of(product);
        });
        when(blocking.get(1L)).thenReturn(product);
        var list = catalog.list();
        var single = catalog.get(1L);
        verifyNoInteractions(blocking);

        StepVerifier.create(list, 0).thenRequest(1).expectNext(product).verifyComplete();
        StepVerifier.create(single).expectNext(product).verifyComplete();
    }

    @Test
    void webFluxClientReadsBothFormatsAndNotFound(@LocalServerPort int port) {
        WebClient client = WebClient.create("http://127.0.0.1:" + port + "/api/reactive/products");
        var list = client.get().accept(MediaType.APPLICATION_NDJSON)
                .retrieve().bodyToFlux(ProductResponse.class);
        StepVerifier.create(list.next().flatMap(first -> client.get().uri("/{id}", first.id())
                        .retrieve().bodyToMono(ProductResponse.class)))
                .expectNextMatches(product -> product.name().equals("Java Workshop"))
                .expectComplete().verify(Duration.ofSeconds(10));
        StepVerifier.create(client.get().uri("/{id}", Long.MAX_VALUE).retrieve().bodyToMono(ProductResponse.class))
                .expectError(WebClientResponseException.NotFound.class).verify(Duration.ofSeconds(10));
    }
}
