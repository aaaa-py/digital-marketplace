package com.example.digitalmarketplace.client;

import com.example.digitalmarketplace.event.MarketplaceEvent;
import com.example.digitalmarketplace.event.MarketplaceEvent.Type;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

public class NotificationClient {
    private final WebClient client;

    public NotificationClient(String baseUrl) {
        this.client = WebClient.create(baseUrl);
    }

    public Flux<MarketplaceEvent> subscribe(Long customerId, Type type) {
        String path = type == Type.AccessGranted ? "access" : "purchases";
        return client.get().uri("/api/events/{path}?customerId={id}", path, customerId)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .retrieve().bodyToFlux(MarketplaceEvent.class);
    }
}
