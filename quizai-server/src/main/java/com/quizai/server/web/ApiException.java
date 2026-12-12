package com.quizai.server.web;

public final class ApiException extends RuntimeException {
    private final int status;
    private final String code;

    public ApiException(int status, String message) {
        this(status, null, message);
    }

    public ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public String code() { return code; }

    public int status() { return status; }
}
