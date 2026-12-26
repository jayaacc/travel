package com.example.java.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice(basePackages = "com.example.java")
public class GlobalExceptionHandler {

    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNotFound(NoResourceFoundException e) {
        return Result.error(404, "接口不存在");
    }

    /**
     * @Valid 校验失败
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；"));
        return Result.error(400, msg.isEmpty() ? "请求参数校验失败" : msg);
    }

    /**
     * 请求体缺失、JSON 格式错误、字段类型不匹配
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleNotReadable(HttpMessageNotReadableException e) {
        // 完全没带请求体
        if (e.getMessage() != null && e.getMessage().contains("Required request body is missing")) {
            return Result.error(400, "请求体不能为空");
        }

        Throwable cause = e.getCause() == null ? e : e.getCause();

        // 字段类型不匹配，例如 budget 传了 "asd"
        if (cause instanceof InvalidFormatException ife) {
            String field = lastProperty(ife);
            if (field != null) {
                String expected = typeName(ife.getTargetType());
                Object value = ife.getValue();
                return Result.error(400,
                        String.format("字段 %s 格式错误，应为%s（当前值：%s）", field, expected, value));
            }
            return Result.error(400, "请求体字段格式错误");
        }

        // 结构不匹配，例如 days 传了对象
        if (cause instanceof MismatchedInputException mie) {
            String field = lastProperty(mie);
            if (field != null) {
                return Result.error(400,
                        String.format("字段 %s 格式错误，应为%s", field, typeName(mie.getTargetType())));
            }
            return Result.error(400, "请求体 JSON 结构与接口不匹配");
        }

        // JSON 语法错误
        if (cause instanceof JacksonException) {
            return Result.error(400, "请求体不是合法的 JSON");
        }

        return Result.error(400, "请求体格式错误，请传入合法的 JSON");
    }

    @ExceptionHandler(AiServiceException.class)
    public Result<Void> handleAiService(AiServiceException e) {
        return Result.error(500, e.getMessage());
    }

    /**
     * 流式接口的客户端主动断开，响应已提交，无需再写任何内容
     */
    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void handleClientDisconnected() {
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("接口异常", e);
        return Result.error(500, "服务器内部错误");
    }

    private String lastProperty(JacksonException e) {
        List<JacksonException.Reference> path = e.getPath();
        if (path == null || path.isEmpty()) {
            return null;
        }
        return path.get(path.size() - 1).getPropertyName();
    }

    private String typeName(Class<?> targetType) {
        if (targetType == null) {
            return "正确的类型";
        }
        if (Number.class.isAssignableFrom(targetType)) {
            return "数字";
        }
        if (targetType == Boolean.class) {
            return "布尔值";
        }
        if (targetType == String.class) {
            return "字符串";
        }
        return "「" + targetType.getSimpleName() + "」";
    }
}
