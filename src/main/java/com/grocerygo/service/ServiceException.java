package com.grocerygo.service;

public class ServiceException extends RuntimeException {
    private final String code;
    public ServiceException(String code, String message) { super(message); this.code = code; }
    public String code() { return code; }
}
