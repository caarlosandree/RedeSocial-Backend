package br.com.api.socialgoose.shared.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Filtro para gerar e propagar loggerId (correlation ID) via MDC.
 * Garante que todos os logs de uma request tenham o mesmo identificador.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LoggingMDCFilter extends OncePerRequestFilter {

    private static final String LOGGER_ID_KEY = "loggerId";
    private static final String REQUEST_ID_KEY = "requestId";
    private static final String USER_ID_KEY = "userId";
    private static final String SERVICE_NAME_KEY = "serviceName";
    private static final String ENVIRONMENT_KEY = "environment";
    private static final String OPERATION_KEY = "operation";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        try {
            // Gerar loggerId único para a request
            String loggerId = generateOrGetLoggerId(request);
            MDC.put(LOGGER_ID_KEY, loggerId);

            // Usar o loggerId também como requestId
            MDC.put(REQUEST_ID_KEY, loggerId);

            // Extrair userId do header se disponível (depois de autenticação)
            String userId = request.getHeader("X-User-Id");
            if (userId != null && !userId.isBlank()) {
                MDC.put(USER_ID_KEY, userId);
            }

            // Definir serviço e ambiente
            MDC.put(SERVICE_NAME_KEY, "socialGoose");
            MDC.put(ENVIRONMENT_KEY, getCurrentEnvironment());

            // Definir operação baseada no método e path
            String operation = request.getMethod() + " " + request.getRequestURI();
            MDC.put(OPERATION_KEY, operation);

            // Log de entrada da request
            if (logger.isDebugEnabled()) {
                logger.debug(String.format("Incoming request: %s %s from %s",
                    request.getMethod(),
                    request.getRequestURI(),
                    request.getRemoteAddr()
                ));
            }

            filterChain.doFilter(request, response);

        } finally {
            // Limpar MDC ao fim da request
            MDC.clear();
        }
    }

    /**
     * Gerar loggerId ou recuperar do header se existir (para tracing distribuído)
     */
    private String generateOrGetLoggerId(HttpServletRequest request) {
        // Tentar recuperar do header X-Logger-Id ou X-Correlation-ID
        String existingLoggerId = request.getHeader("X-Logger-Id");
        if (existingLoggerId != null && !existingLoggerId.isBlank()) {
            return existingLoggerId;
        }

        existingLoggerId = request.getHeader("X-Correlation-ID");
        if (existingLoggerId != null && !existingLoggerId.isBlank()) {
            return existingLoggerId;
        }

        // Gerar novo loggerId curto (primeiros 8 caracteres do UUID)
        return UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * Obter ambiente atual
     */
    private String getCurrentEnvironment() {
        String env = System.getProperty("spring.profiles.active");
        if (env == null || env.isBlank()) {
            env = System.getenv("SPRING_PROFILES_ACTIVE");
        }
        return env != null && !env.isBlank() ? env : "default";
    }
}
