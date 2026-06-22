package com.aicc.silverlink.global.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * /api/internal/** 경로에 대해 X-Internal-Api-Key 헤더를 검증하는 필터.
 * 내부 서비스(CallBot, AI서버)만 호출할 수 있도록 보호한다.
 */
@Slf4j
@Component
public class InternalApiKeyFilter extends OncePerRequestFilter {

    private static final String INTERNAL_PATH_PREFIX = "/api/internal/";
    private static final String API_KEY_HEADER = "X-Internal-Api-Key";

    @Value("${internal.api-key:#{null}}")
    private String expectedApiKey;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();

        if (path.startsWith(INTERNAL_PATH_PREFIX)) {
            if (expectedApiKey == null || expectedApiKey.isBlank()) {
                log.warn("[InternalApiKeyFilter] No internal API key configured. Blocking request to: {}", path);
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"error\":\"FORBIDDEN\",\"message\":\"Internal API key not configured\"}");
                return;
            }

            String providedKey = request.getHeader(API_KEY_HEADER);
            if (!expectedApiKey.equals(providedKey)) {
                log.warn("[InternalApiKeyFilter] Invalid or missing API key for internal endpoint: {}", path);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"error\":\"UNAUTHORIZED\",\"message\":\"Invalid internal API key\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
