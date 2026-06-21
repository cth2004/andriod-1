package com.example.trace.data.remote.dto;

public class ApiResponse<T> {

    public int code;
    public String message;
    public T data;
}
