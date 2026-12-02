package com.recoia.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Technical service n°3: API Gateway.
 * The Angular app only knows ONE address: http://localhost:8080.
 * The gateway looks at the URL and forwards the request to the right microservice.
 * "lb://user-service" means: ask Eureka for the address of user-service (lb = load balancer).
 */
@SpringBootApplication
public class GatewayServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayServiceApplication.class, args);
    }

    @Bean
    RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("user-service", r -> r.path("/api/auth/**", "/api/users/**")
                        .uri("lb://user-service"))
                .route("catalog-service", r -> r.path("/api/books/**", "/graphql")
                        .uri("lb://catalog-service"))
                .route("activity-service", r -> r.path("/api/activity/**")
                        .uri("lb://activity-service"))
                .route("recommendation-service", r -> r.path("/api/recommendations/**", "/api/chat/**")
                        .uri("lb://recommendation-service"))
                .build();
    }

    /** Allows the Angular dev server (localhost:4200) to call the gateway from the browser. */
    @Bean
    CorsWebFilter corsWebFilter(@Value("${recoia.cors.allowed-origin}") String allowedOrigin) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(allowedOrigin));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsWebFilter(source);
    }
}
