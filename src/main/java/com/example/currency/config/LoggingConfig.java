package com.example.currency.config;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class LoggingConfig {

    @Bean
    public Filter mdcTraceFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request,
                                            HttpServletResponse response,
                                            FilterChain filterChain) throws ServletException, IOException {
                String traceId = UUID.randomUUID().toString();
                MDC.put("traceId", traceId);
                try {
                    filterChain.doFilter(request, response);
                }
                finally {
                    MDC.remove("traceId");
                }
            }
        };
    }

    @Bean
    public ExchangeFilterFunction outboundLoggingFilter() {
        org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger("OUTBOUND");
        return (ClientRequest request, ExchangeFunction next) -> {
            long start = System.currentTimeMillis();
            logger.info("OUTBOUND_START method={} uri={}", request.method(), request.url());
            return next.exchange(request).
                    doOnSuccess(response -> {
                        long dur = System.currentTimeMillis() - start;
                        logger.info("OUTBOUND_END method={} uri={} status={} durationMs={}",
                                request.method(), request.url(), response.statusCode().value(), dur);
                    }).
                    doOnError(err -> {
                        long dur = System.currentTimeMillis() - start;
                        logger.error("OUTBOUND_ERROR method={} uri={} error={} durationMs={}",
                                request.method(), request.url(), err.toString(), dur);
                    });
        };
    }

    @Bean
    public WebClient.Builder webClientBuilder(ExchangeFilterFunction outboundLoggingFilter) {
        return WebClient.builder().filter(outboundLoggingFilter);
    }
}
