package com.eventledger.gateway.config;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.context.Scope;
import org.springframework.stereotype.Component;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;

@Component
public class TracingConfig implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, jakarta.servlet.ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) request;
        String traceId = java.util.UUID.randomUUID().toString();
        org.slf4j.MDC.put("traceId", traceId);
        chain.doFilter(request, response);
        org.slf4j.MDC.remove("traceId");
    }
}
