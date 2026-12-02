package com.recoia.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * Security in ONE place: every request goes through this filter before being routed.
 *
 * 1. Public URLs (login, register, book images) pass directly.
 * 2. Otherwise the request must contain "Authorization: Bearer <token>".
 * 3. The token (JWT) is verified with the shared secret.
 * 4. Admin-only URLs are refused (403) if the role is not ADMIN.
 * 5. The gateway adds two headers for the microservices:
 *    X-User-Id and X-User-Role. The microservices trust these headers.
 */
@Component
public class AuthFilter implements GlobalFilter, Ordered {

    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String USER_ROLE_HEADER = "X-User-Role";

    private final SecretKey key;

    public AuthFilter(@Value("${recoia.jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        if (isPublic(path, method)) {
            // remove any fake identity headers sent by a client
            ServerHttpRequest cleaned = request.mutate()
                    .headers(h -> { h.remove(USER_ID_HEADER); h.remove(USER_ROLE_HEADER); })
                    .build();
            return chain.filter(exchange.mutate().request(cleaned).build());
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }

        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(authHeader.substring(7))
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }

        final String userId = claims.getSubject();
        final String role = claims.get("role", String.class);

        if (isAdminOnly(path, method) && !"ADMIN".equals(role)) {
            return reject(exchange, HttpStatus.FORBIDDEN);
        }

        ServerHttpRequest withIdentity = request.mutate()
                .headers(h -> {
                    h.set(USER_ID_HEADER, userId);
                    h.set(USER_ROLE_HEADER, role);
                })
                .build();
        return chain.filter(exchange.mutate().request(withIdentity).build());
    }

    /** URLs that do not need a token. */
    private boolean isPublic(String path, HttpMethod method) {
        if (path.startsWith("/api/auth/")) return true;
        // <img src="..."> cannot send a token, so book images are public
        return HttpMethod.GET.equals(method) && path.matches("/api/books/\\d+/image");
    }

    /** URLs reserved to the administrator. */
    private boolean isAdminOnly(String path, HttpMethod method) {
        if (path.startsWith("/api/books") && !HttpMethod.GET.equals(method)) return true; // create, update, delete, import
        if (path.startsWith("/api/activity/stats")) return true;
        if (path.startsWith("/api/recommendations/stats")) return true;
        if (path.startsWith("/api/recommendations/admin")) return true;
        if (path.matches("/api/users/\\d+/profile")) return true;                       // internal (Feign) or admin
        return path.equals("/api/users") && HttpMethod.GET.equals(method);           // list of students
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status) {
        exchange.getResponse().setStatusCode(status);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -1; // run before the routing filters
    }
}
