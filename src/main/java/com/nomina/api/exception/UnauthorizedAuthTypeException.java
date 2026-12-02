package com.nomina.api.exception;

public class UnauthorizedAuthTypeException extends RuntimeException {
    public UnauthorizedAuthTypeException(String username, String authType, String role) {
        super(String.format("El usuario '%s' con rol '%s' no tiene permitido autenticarse con '%s'", username, role, authType));
    }
    public UnauthorizedAuthTypeException(String message) {
        super(message);
    }
}
