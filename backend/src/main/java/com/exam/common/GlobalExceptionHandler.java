package com.exam.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.servlet.http.HttpServletResponse;

/**
 * 全局异常处理器：业务异常保真返回 code，未预期异常统一 500 并记录日志
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public Result<Void> biz(BizException e, HttpServletResponse response) {
        response.setStatus(e.getCode());
        return Result.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<Void> valid(Exception e, HttpServletResponse response) {
        String msg = "参数校验失败";
        if (e instanceof MethodArgumentNotValidException) {
            MethodArgumentNotValidException m = (MethodArgumentNotValidException) e;
            if (m.getBindingResult().getFieldError() != null) {
                msg = m.getBindingResult().getFieldError().getDefaultMessage();
            }
        } else if (e instanceof BindException) {
            BindException b = (BindException) e;
            if (b.getBindingResult().getFieldError() != null) {
                msg = b.getBindingResult().getFieldError().getDefaultMessage();
            }
        }
        response.setStatus(400);
        return Result.fail(400, msg);
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, HttpMessageNotReadableException.class})
    public Result<Void> badRequest(Exception e, HttpServletResponse response) {
        response.setStatus(400);
        return Result.fail(400, "请求参数缺失或格式错误");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> other(Exception e, HttpServletResponse response) {
        log.error("未处理异常", e);
        response.setStatus(500);
        return Result.fail(500, "服务器内部错误：" + e.getMessage());
    }
}
