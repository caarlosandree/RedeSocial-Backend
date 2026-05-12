package br.com.api.socialgoose.shared.logging;

import java.util.regex.Pattern;

/**
 * Utilitário para mascarar dados sensíveis em logs.
 * Protege informações como senhas, tokens, CPF, CNPJ, e-mail, telefone, etc.
 */
public final class SensitiveDataMask {

    private static final String MASK = "****";
    private static final String EMAIL_MASK = "***@***.***";
    private static final String PHONE_MASK = "***-***-****";
    private static final String CPF_MASK = "***.***.***-**";
    private static final String CNPJ_MASK = "**.***.***/****-**";

    // Padrões regex para detecção de dados sensíveis
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
        "(?i)(password|passwd|pwd|senha)\\s*[=:]\\s*['\"]?([^'\"\\s]+)['\"]?",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern TOKEN_PATTERN = Pattern.compile(
        "(?i)(token|authorization|bearer|apikey|api-key|secret)\\s*[=:]\\s*['\"]?([a-zA-Z0-9\\-._~+/]+)['\"]?",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Z|a-z]{2,}\\b"
    );

    private static final Pattern PHONE_PATTERN = Pattern.compile(
        "\\b(\\+?\\d{1,3}[-.\\s]?)?\\(?(\\d{2,3})\\)?[-.\\s]?\\d{3}[-.\\s]?\\d{4}\\b"
    );

    private static final Pattern CPF_PATTERN = Pattern.compile(
        "\\b\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}\\b"
    );

    private static final Pattern CNPJ_PATTERN = Pattern.compile(
        "\\b\\d{2}\\.?\\d{3}\\.?\\d{3}/?\\d{4}-?\\d{2}\\b"
    );

    private static final Pattern CREDIT_CARD_PATTERN = Pattern.compile(
        "\\b\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4}\\b"
    );

    private static final Pattern SSN_PATTERN = Pattern.compile(
        "\\b\\d{3}-\\d{2}-\\d{4}\\b"
    );

    private static final Pattern JWT_PATTERN = Pattern.compile(
        "eyJ[a-zA-Z0-9_-]+\\.eyJ[a-zA-Z0-9_-]+\\.[a-zA-Z0-9_-]+"
    );

    private SensitiveDataMask() {
        // Utilitário estático - não instanciar
    }

    /**
     * Mascarar todos os dados sensíveis em uma string.
     */
    public static String mask(String input) {
        if (input == null || input.isBlank()) {
            return input;
        }

        String masked = input;

        // Mascarar em ordem de especificidade (do mais específico para o mais geral)
        masked = maskJWT(masked);
        masked = maskPasswords(masked);
        masked = maskTokens(masked);
        masked = maskCreditCards(masked);
        masked = maskSSN(masked);
        masked = maskCPF(masked);
        masked = maskCNPJ(masked);
        masked = maskEmail(masked);
        masked = maskPhone(masked);

        return masked;
    }

    /**
     * Mascarar passwords
     */
    private static String maskPasswords(String input) {
        return PASSWORD_PATTERN.matcher(input).replaceAll("$1=" + MASK);
    }

    /**
     * Mascarar tokens e authorization headers
     */
    private static String maskTokens(String input) {
        return TOKEN_PATTERN.matcher(input).replaceAll("$1=" + MASK);
    }

    /**
     * Mascarar e-mails
     */
    private static String maskEmail(String input) {
        return EMAIL_PATTERN.matcher(input).replaceAll(EMAIL_MASK);
    }

    /**
     * Mascarar telefones
     */
    private static String maskPhone(String input) {
        return PHONE_PATTERN.matcher(input).replaceAll(PHONE_MASK);
    }

    /**
     * Mascarar CPF
     */
    private static String maskCPF(String input) {
        return CPF_PATTERN.matcher(input).replaceAll(CPF_MASK);
    }

    /**
     * Mascarar CNPJ
     */
    private static String maskCNPJ(String input) {
        return CNPJ_PATTERN.matcher(input).replaceAll(CNPJ_MASK);
    }

    /**
     * Mascarar cartões de crédito
     */
    private static String maskCreditCards(String input) {
        return CREDIT_CARD_PATTERN.matcher(input).replaceAll("****-****-****-****");
    }

    /**
     * Mascarar SSN (Social Security Number)
     */
    private static String maskSSN(String input) {
        return SSN_PATTERN.matcher(input).replaceAll("***-**-****");
    }

    /**
     * Mascarar JWT tokens
     */
    private static String maskJWT(String input) {
        return JWT_PATTERN.matcher(input).replaceAll("eyJ*****.eyJ*****.*****");
    }

    /**
     * Mascarar valor específico se parecer sensível
     */
    public static String maskIfSensitive(String key, String value) {
        if (value == null || value.isBlank()) {
            return value;
        }

        String lowerKey = key.toLowerCase();
        if (lowerKey.contains("password") || 
            lowerKey.contains("pwd") || 
            lowerKey.contains("senha") ||
            lowerKey.contains("secret") ||
            lowerKey.contains("token") ||
            lowerKey.contains("authorization") ||
            lowerKey.contains("apikey") ||
            lowerKey.contains("creditcard") ||
            lowerKey.contains("cvv")) {
            return MASK;
        }

        return value;
    }
}
