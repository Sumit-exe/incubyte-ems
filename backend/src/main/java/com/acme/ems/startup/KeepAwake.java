package com.acme.ems.startup;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.Disposable;
import reactor.core.Disposables;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Visits this API's own public address, because free hosting puts it to sleep after 15 quiet minutes.
 *
 * <p>Render sets the address on every web service, so this does nothing anywhere else. The request
 * does not touch the database, which can still sleep.
 */
@Component
@ConditionalOnProperty("RENDER_EXTERNAL_URL")
class KeepAwake implements DisposableBean {

    /** Short enough that one failed visit does not lead to 15 quiet minutes. */
    private static final Duration INTERVAL = Duration.ofMinutes(5);
    private static final Duration TIMEOUT = Duration.ofSeconds(30);
    private static final Logger log = LoggerFactory.getLogger(KeepAwake.class);

    private final WebClient web;
    private final Duration interval;
    private Disposable visits = Disposables.disposed();

    @Autowired
    KeepAwake(@Value("${RENDER_EXTERNAL_URL}") String publicUrl) {
        this(publicUrl, INTERVAL);
    }

    KeepAwake(String publicUrl, Duration interval) {
        this.web = WebClient.create(publicUrl);
        this.interval = interval;
    }

    @EventListener(ApplicationReadyEvent.class)
    void start() {
        log.info("Keeping the API awake with a request every {} minutes", interval.toMinutes());
        visits = Flux.interval(interval).onBackpressureDrop().concatMap(tick -> visit()).subscribe();
    }

    @Override
    public void destroy() {
        visits.dispose();
    }

    /** A failure is only logged, so the next visit still happens. */
    private Mono<Void> visit() {
        return web.get().uri("/api/health/liveness").retrieve().toBodilessEntity()
                .timeout(TIMEOUT)
                .doOnError(error -> log.warn("Keep-awake request failed: {}", error.toString()))
                .onErrorComplete()
                .then();
    }
}
