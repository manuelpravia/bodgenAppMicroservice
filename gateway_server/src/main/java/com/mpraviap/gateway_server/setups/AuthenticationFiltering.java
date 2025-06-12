package com.mpraviap.gateway_server.setups;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.OrderedGatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import com.mpraviap.gateway_server.setups.ResponseUtils;

/**
 *
 * @author manuelpravia
 */

@Slf4j
@Component
public class AuthenticationFiltering extends AbstractGatewayFilterFactory<AuthenticationFiltering.Config>{

    private static final String BEARER_PREFIX = "Bearer ";
    private final WebClient.Builder webclientBuilder;

    public AuthenticationFiltering(WebClient.Builder webclientBuilder) {
        super(Config.class);
        this.webclientBuilder = webclientBuilder;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return new OrderedGatewayFilter((exchange, chain) -> {
            log.info("filtro de autenticación ejecutándose...");

            if (!exchange.getRequest().getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing Authorization header");
            }

            String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bad Authorization structure");
            }

            String token = authHeader.substring(BEARER_PREFIX.length());
            log.info("Token recibido: {}", token);

            return webclientBuilder.build()
                    .get()
                    .uri("lb://security-service/authentication/valid")
                    .header(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + token)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, clientResponse -> {
                        log.warn("Token inválido o expirado");
                        return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token inválido o expirado"));
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, clientResponse -> {
                        log.error("Error en el servidor de autenticación");
                        return Mono.error(new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error del servidor de autenticación"));
                    })
                    .bodyToMono(JsonNode.class)
                    .map(response -> {
                        if (response != null && response.has("is_valid") && !response.get("is_valid").asBoolean()) {
                            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token no válido");
                        }
                        return exchange;
                    })
                    .flatMap(chain::filter)
                    .onErrorResume(ResponseStatusException.class, ex -> {
                        if (ex.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                            return ResponseUtils.unauthorizedResponse(exchange, ex.getReason());
                        } else if (ex.getStatusCode() == HttpStatus.INTERNAL_SERVER_ERROR) {
                            return ResponseUtils.internalServerError(exchange, ex.getReason());
                        }
                        return Mono.error(ex); // si es otra excepción, déjala pasar
                    });
        }, 1);
    }


    public static class Config{

    }
}
