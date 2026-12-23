package com.acme.ems.startup;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;

class KeepAwakeTest {

    @Test
    void keepsVisitingAfterAFailureUntilStopped() throws InterruptedException {
        BlockingQueue<String> visits = new LinkedBlockingQueue<>();
        DisposableServer server = HttpServer.create()
                .port(0)
                .handle((request, response) -> {
                    visits.add(request.uri());
                    return response.status(500).send();
                })
                .bindNow();
        KeepAwake keepAwake = new KeepAwake("http://localhost:" + server.port(), Duration.ofMillis(20));
        try {
            keepAwake.start();

            assertThat(visits.poll(5, TimeUnit.SECONDS)).isEqualTo("/api/health/liveness");
            assertThat(visits.poll(5, TimeUnit.SECONDS)).isEqualTo("/api/health/liveness");
        } finally {
            keepAwake.destroy();
            server.disposeNow();
        }
    }
}
