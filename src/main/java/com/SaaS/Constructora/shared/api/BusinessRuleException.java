package com.SaaS.Constructora.shared.api;

import org.springframework.http.HttpStatus;

import java.util.Map;

/** Excepción de negocio con código semántico para el contrato ApiError. */
public class BusinessRuleException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final Map<String, String> details;

    public BusinessRuleException(HttpStatus status, String code, String message) {
        this(status, code, message, Map.of());
    }

    public BusinessRuleException(HttpStatus status, String code, String message, Map<String, String> details) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details == null ? Map.of() : Map.copyOf(details);
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public Map<String, String> getDetails() { return details; }
}
