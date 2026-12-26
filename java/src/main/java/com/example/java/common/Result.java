package com.example.java.common;

import lombok.Data;

@Data
public class Result<T> {

    private boolean success;
    private int code;
    private T data;
    private String msg;

    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.success = true;
        r.code = 200;
        r.data = data;
        r.msg = "成功";
        return r;
    }

    public static <T> Result<T> error(int code, String msg) {
        Result<T> r = new Result<>();
        r.success = false;
        r.code = code;
        r.data = null;
        r.msg = msg;
        return r;
    }
}
