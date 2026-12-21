package com.example.digitalmarketplace.controller;

import com.example.digitalmarketplace.event.MarketplaceEvent;
import com.example.digitalmarketplace.event.MarketplaceEvent.Type;
import com.example.digitalmarketplace.service.NotificationService;
import com.example.digitalmarketplace.service.PurchaseService;
import jakarta.validation.constraints.Positive;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import java.time.Duration;

@RestController
@RequestMapping("/api/events")
@Validated
public class NotificationController {
    private final NotificationService notifications;
    private final PurchaseService purchases;

    public NotificationController(NotificationService notifications, PurchaseService purchases) {
        this.notifications = notifications;
        this.purchases = purchases;
    }

    @GetMapping(value = "/access", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<MarketplaceEvent>> access(@RequestParam @Positive Long customerId) {
        return stream(customerId, Type.AccessGranted);
    }

    @GetMapping(value = "/purchases", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<MarketplaceEvent>> purchases(@RequestParam @Positive Long customerId) {
        return stream(customerId, Type.ProductPurchased);
    }

    private Flux<ServerSentEvent<MarketplaceEvent>> stream(Long customerId, Type type) {
        var heartbeat = Flux.interval(Duration.ofSeconds(15))
                .map(tick -> ServerSentEvent.<MarketplaceEvent>builder().comment("keep-alive").build());
        return Mono.fromCallable(() -> purchases.customer(customerId))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(customer -> notifications.feed(customer.id(), type)
                        .map(event -> ServerSentEvent.builder(event)
                                .id(event.eventId().toString()).event(event.eventType().name()).build())
                        .mergeWith(heartbeat)
                        .startWith(ServerSentEvent.<MarketplaceEvent>builder().comment("connected").build()));
    }
}
