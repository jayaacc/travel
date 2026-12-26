package com.example.java.common;

/**
 * 大模型调用异常，统一返回 500 与可读提示
 */
public class AiServiceException extends RuntimeException {

    public AiServiceException(String message) {
        super(message);
    }

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
