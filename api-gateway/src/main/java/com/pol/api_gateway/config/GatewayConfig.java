package com.pol.api_gateway.config;

import com.pol.api_gateway.service.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

@Configuration
public class GatewayConfig {

    private final JwtService jwtService;

    public GatewayConfig(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    private JwtAuthorizationFilter getJwtAuthorizationFilter(List<String> roles) {
        return new JwtAuthorizationFilter(jwtService, roles);
    }

    @Bean
    public RouteLocator myRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("auth_route", r -> r.path("/auth/**")
                        .filters(f ->
                                f.rewritePath("/auth(?<segment>/?.*)", "/user-service/auth${segment}"))
                        .uri(USER_SERVICE_LB))

                .route("user_service_swagger_ui", r -> r.path("/swagger-ui/index.html")
                        .filters(f ->
                                f.rewritePath("(?<segment>/?.*)", "/user-service${segment}"))
                        .uri(USER_SERVICE_LB))

                .route("user_profile", r -> r.path("/profile")
                        .filters(f -> f
                                .rewritePath("/profile(?<segment>/?.*)", "/user-service/profile${segment}")
                                .filter(getJwtAuthorizationFilter(ALL_ROLES)))
                        .uri(USER_SERVICE_LB))

                .route("blog_service_blogs", r -> r.path("/blogs/**")
                        .filters(f -> f.rewritePath("/blogs(?<segment>/?.*)", "/blog-service/blogs${segment}"))
                        .uri(BLOG_SERVICE_LB))

                .route("blog_service_tags", r -> r.path("/tags/**")
                        .filters(f -> f.rewritePath("/tags(?<segment>/?.*)", "/blog-service/tags${segment}"))
                        .uri(BLOG_SERVICE_LB))

                .route("blog_service_admin", r -> r.path("/admin/**")
                        .filters(f ->
                                f.rewritePath("/admin(?<segment>/?.*)", "/blog-service/admin${segment}")
                                        .filter(getJwtAuthorizationFilter(ADMIN_ONLY))
                        )
                        .uri(BLOG_SERVICE_LB))
                .build();

    }

    private static final List<String> ADMIN_ONLY = List.of("ADMIN");
    private static final List<String> STUDENT_ONLY = List.of("STUDENT");
    private static final List<String> PARENT_ONLY = List.of("PARENT");
    private static final List<String> ALL_ROLES = List.of("STUDENT", "PARENT", "ADMIN");

    private static final String USER_SERVICE_LB = "lb://USER-SERVICE";
    private static final String BLOG_SERVICE_LB = "lb://BLOG-SERVICE";
}

