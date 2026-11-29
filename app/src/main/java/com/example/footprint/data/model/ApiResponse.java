package com.example.footprint.data.model;

public class ApiResponse<T> {

    private int code;
    private boolean success;
    private String message;
    private T data;

    public int getCode() {
        return code;
    }

    public boolean isSuccess() {
        if (code != 0) {
            return code >= 200 && code < 300;
        }

        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }
}