package br.com.api.socialgoose.shared.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Logger estruturado com suporte a duração de operações e mascaramento automático.
 * Uso recomendado para logs de negócio e operações críticas.
 */
public class StructuredLogger {

    private final Logger logger;

    private StructuredLogger(Class<?> clazz) {
        this.logger = LoggerFactory.getLogger(clazz);
    }

    public static StructuredLogger create(Class<?> clazz) {
        return new StructuredLogger(clazz);
    }

    /**
     * Log de informação com mensagem simples
     */
    public void info(String message) {
        logger.info(SensitiveDataMask.mask(message));
    }

    /**
     * Log de informação com mensagem e parâmetros
     */
    public void info(String message, Object... params) {
        Object[] maskedParams = maskParams(params);
        logger.info(SensitiveDataMask.mask(message), maskedParams);
    }

    /**
     * Log de informação com mapa de contexto
     */
    public void info(String message, Map<String, Object> context) {
        String maskedMessage = SensitiveDataMask.mask(message);
        Map<String, Object> maskedContext = maskContext(context);
        logger.info("{} | Context: {}", maskedMessage, maskedContext);
    }

    /**
     * Log de aviso
     */
    public void warn(String message) {
        logger.warn(SensitiveDataMask.mask(message));
    }

    /**
     * Log de aviso com parâmetros
     */
    public void warn(String message, Object... params) {
        Object[] maskedParams = maskParams(params);
        logger.warn(SensitiveDataMask.mask(message), maskedParams);
    }

    /**
     * Log de erro com exceção
     */
    public void error(String message, Throwable throwable) {
        logger.error(SensitiveDataMask.mask(message), throwable);
    }

    /**
     * Log de erro com exceção e código de erro
     */
    public void error(String message, String errorCode, Throwable throwable) {
        MDC.put("errorCode", errorCode);
        try {
            logger.error(SensitiveDataMask.mask(message), throwable);
        } finally {
            MDC.remove("errorCode");
        }
    }

    /**
     * Log de erro com código de erro e contexto
     */
    public void error(String message, String errorCode, Map<String, Object> context, Throwable throwable) {
        MDC.put("errorCode", errorCode);
        try {
            String maskedMessage = SensitiveDataMask.mask(message);
            Map<String, Object> maskedContext = maskContext(context);
            logger.error("{} | ErrorCode: {} | Context: {}", maskedMessage, errorCode, maskedContext, throwable);
        } finally {
            MDC.remove("errorCode");
        }
    }

    /**
     * Log de debug
     */
    public void debug(String message) {
        logger.debug(SensitiveDataMask.mask(message));
    }

    /**
     * Log de debug com parâmetros
     */
    public void debug(String message, Object... params) {
        Object[] maskedParams = maskParams(params);
        logger.debug(SensitiveDataMask.mask(message), maskedParams);
    }

    /**
     * Executar operação com medição de duração
     */
    public <T> T withDuration(String operationName, Supplier<T> operation) {
        Instant start = Instant.now();
        try {
            T result = operation.get();
            Duration duration = Duration.between(start, Instant.now());
            info("Operation {} completed successfully", operationName);
            MDC.put("duration", String.valueOf(duration.toMillis()));
            MDC.put("operation", operationName);
            try {
                info("Operation duration: {}ms", duration.toMillis());
            } finally {
                MDC.remove("duration");
                MDC.remove("operation");
            }
            return result;
        } catch (Exception e) {
            Duration duration = Duration.between(start, Instant.now());
            MDC.put("duration", String.valueOf(duration.toMillis()));
            MDC.put("operation", operationName);
            try {
                error("Operation {} failed after {}ms", operationName, e);
            } finally {
                MDC.remove("duration");
                MDC.remove("operation");
            }
            throw e;
        }
    }

    /**
     * Executar operação com medição de duração (void)
     */
    public void withDuration(String operationName, Runnable operation) {
        Instant start = Instant.now();
        try {
            operation.run();
            Duration duration = Duration.between(start, Instant.now());
            info("Operation {} completed successfully", operationName);
            MDC.put("duration", String.valueOf(duration.toMillis()));
            MDC.put("operation", operationName);
            try {
                info("Operation duration: {}ms", duration.toMillis());
            } finally {
                MDC.remove("duration");
                MDC.remove("operation");
            }
        } catch (Exception e) {
            Duration duration = Duration.between(start, Instant.now());
            MDC.put("duration", String.valueOf(duration.toMillis()));
            MDC.put("operation", operationName);
            try {
                error("Operation {} failed after {}ms", operationName, e);
            } finally {
                MDC.remove("duration");
                MDC.remove("operation");
            }
            throw e;
        }
    }

    /**
     * Mascarar parâmetros de log
     */
    private Object[] maskParams(Object[] params) {
        if (params == null) {
            return null;
        }
        
        Object[] masked = new Object[params.length];
        for (int i = 0; i < params.length; i++) {
            if (params[i] instanceof String) {
                masked[i] = SensitiveDataMask.mask((String) params[i]);
            } else {
                masked[i] = params[i];
            }
        }
        return masked;
    }

    /**
     * Mascarar contexto (mapa de valores)
     */
    private Map<String, Object> maskContext(Map<String, Object> context) {
        if (context == null) {
            return null;
        }
        
        Map<String, Object> masked = new java.util.HashMap<>();
        for (Map.Entry<String, Object> entry : context.entrySet()) {
            if (entry.getValue() instanceof String) {
                masked.put(entry.getKey(), SensitiveDataMask.mask((String) entry.getValue()));
            } else {
                masked.put(entry.getKey(), entry.getValue());
            }
        }
        return masked;
    }

    /**
     * Verificar se nível de debug está habilitado
     */
    public boolean isDebugEnabled() {
        return logger.isDebugEnabled();
    }

    /**
     * Verificar se nível de info está habilitado
     */
    public boolean isInfoEnabled() {
        return logger.isInfoEnabled();
    }

    /**
     * Verificar se nível de warn está habilitado
     */
    public boolean isWarnEnabled() {
        return logger.isWarnEnabled();
    }

    /**
     * Verificar se nível de error está habilitado
     */
    public boolean isErrorEnabled() {
        return logger.isErrorEnabled();
    }
}
