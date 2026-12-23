package com.acme.ems.monitoring;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/** Notes every response that says the API itself failed (5xx). */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class ErrorCountFilter implements WebFilter {

    private final RecentErrors errors;

    ErrorCountFilter(RecentErrors errors) {
        this.errors = errors;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // The health check answers 503 when the database is away, which is a report and not an error.
        if (!exchange.getRequest().getPath().value().startsWith("/api/health")) {
            // The status is final only now, after any error has been turned into a response.
            exchange.getResponse().beforeCommit(() -> Mono.fromRunnable(() -> {
                HttpStatusCode status = exchange.getResponse().getStatusCode();
                if (status != null && status.is5xxServerError()) {
                    errors.add();
                }
            }));
        }
        return chain.filter(exchange);
    }
}
