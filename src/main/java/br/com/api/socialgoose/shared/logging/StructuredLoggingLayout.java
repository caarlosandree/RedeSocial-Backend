package br.com.api.socialgoose.shared.logging;

import ch.qos.logback.classic.PatternLayout;
import ch.qos.logback.classic.spi.ILoggingEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Layout customizado para logs estruturados com campos obrigatórios.
 * Formata logs em JSON para produção e em formato legível para desenvolvimento.
 */
public class StructuredLoggingLayout extends PatternLayout {

    private static final String ISO8601_PATTERN = "%d{yyyy-MM-dd'T'HH:mm:ss.SSSXXX}";

    @Override
    public String doLayout(ILoggingEvent event) {
        Map<String, Object> logMap = new HashMap<>();

        // Campos obrigatórios
        logMap.put("timestamp", event.getTimeStamp());
        logMap.put("level", event.getLevel().toString());
        logMap.put("serviceName", getMDCValue(event, "serviceName", "socialGoose"));
        logMap.put("environment", getMDCValue(event, "environment", "default"));
        logMap.put("thread", event.getThreadName());
        logMap.put("logger", event.getLoggerName());
        logMap.put("loggerId", getMDCValue(event, "loggerId", "N/A"));
        logMap.put("requestId", getMDCValue(event, "requestId", null));
        logMap.put("userId", getMDCValue(event, "userId", null));
        logMap.put("operation", getMDCValue(event, "operation", null));

        // Adicionar duração se disponível
        String duration = getMDCValue(event, "duration", null);
        if (duration != null) {
            logMap.put("duration", duration);
        }

        // Mensagem mascarada
        String formattedMessage = event.getFormattedMessage();
        String maskedMessage = SensitiveDataMask.mask(formattedMessage);
        logMap.put("message", maskedMessage);

        // Stacktrace apenas para erros
        if (event.getThrowableProxy() != null) {
            logMap.put("exception", getExceptionDetails(event));
        }

        // Adicionar traceId e spanId do OpenTelemetry se disponível
        String traceId = event.getMDCPropertyMap().get("traceId");
        String spanId = event.getMDCPropertyMap().get("spanId");
        if (traceId != null) {
            logMap.put("traceId", traceId);
        }
        if (spanId != null) {
            logMap.put("spanId", spanId);
        }

        return toJson(logMap);
    }

    /**
     * Obter valor do MDC ou valor padrão
     */
    private String getMDCValue(ILoggingEvent event, String key, String defaultValue) {
        String value = event.getMDCPropertyMap().get(key);
        return value != null ? value : defaultValue;
    }

    /**
     * Extrair detalhes da exceção de forma segura
     */
    private Map<String, String> getExceptionDetails(ILoggingEvent event) {
        Map<String, String> exception = new HashMap<>();
        
        if (event.getThrowableProxy() != null) {
            exception.put("type", event.getThrowableProxy().getClassName());
            
            String message = event.getThrowableProxy().getMessage();
            if (message != null) {
                exception.put("message", SensitiveDataMask.mask(message));
            }
        }
        
        return exception;
    }

    /**
     * Converter mapa para JSON (implementação simples sem dependência externa)
     */
    private String toJson(Map<String, Object> map) {
        StringBuilder json = new StringBuilder();
        json.append("{");
        
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) {
                json.append(",");
            }
            first = false;
            
            json.append("\"").append(entry.getKey()).append("\":");
            
            Object value = entry.getValue();
            if (value == null) {
                json.append("null");
            } else if (value instanceof String) {
                json.append("\"").append(escapeJson((String) value)).append("\"");
            } else if (value instanceof Number) {
                json.append(value);
            } else {
                json.append("\"").append(escapeJson(value.toString())).append("\"");
            }
        }
        
        json.append("}");
        return json.toString();
    }

    /**
     * Escapar caracteres especiais JSON
     */
    private String escapeJson(String input) {
        if (input == null) {
            return "";
        }
        
        return input
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\b", "\\b")
            .replace("\f", "\\f")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t");
    }
}
