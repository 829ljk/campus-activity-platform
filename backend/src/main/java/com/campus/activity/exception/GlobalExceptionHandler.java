package com.campus.activity.exception;

import com.campus.activity.dto.ApiDtos.MessageResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MissingRequestHeaderException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ApiException.class)
    ResponseEntity<MessageResponse> handleApi(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(new MessageResponse(e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<MessageResponse> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst().map(f -> f.getField() + "：" + f.getDefaultMessage()).orElse("请求参数有误");
        return ResponseEntity.badRequest().body(new MessageResponse(message));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    ResponseEntity<MessageResponse> handleMissingHeader(MissingRequestHeaderException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new MessageResponse("请先登录"));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<MessageResponse> handleOther(Exception e) {
        log.error("Unhandled API exception", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new MessageResponse("服务器暂时无法处理请求"));
    }
}
