package com.zero.common.web;

import com.zero.common.error.BusinessException;
import com.zero.common.error.CommonErrorCode;
import com.zero.common.error.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 모든 오류를 ApiErrorResponse 형식으로 바꾼다.
 * 스프링 MVC 표준 예외(경로 없음, 메서드 불일치, 헤더 누락, 형식 오류, 검증 실패 등)는
 * ResponseEntityExceptionHandler가 원래 상태 코드(4xx)를 정하고, 여기서 본문만 바꾼다.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<ApiErrorResponse> handleBusiness(BusinessException e) {
        log.info("business error: {}", e.errorCode().code());
        return ResponseEntity.status(e.errorCode().status()).body(body(e.errorCode()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiErrorResponse> handleUnexpected(Exception e) {
        log.error("unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body(CommonErrorCode.INTERNAL_ERROR));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception e, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ErrorCode code = codeFor(status);
        if (status.is5xxServerError()) {
            log.error("framework error", e);
        } else {
            // 예외 메시지에는 클라이언트 입력이 들어갈 수 있어 남기지 않는다(로그 위조 방지).
            log.info("client error: {} {}", status.value(), e.getClass().getSimpleName());
        }
        return ResponseEntity.status(status).headers(headers).body(body(code));
    }

    private static ErrorCode codeFor(HttpStatusCode status) {
        if (status.is5xxServerError()) {
            return CommonErrorCode.INTERNAL_ERROR;
        }
        if (status.value() == HttpStatus.NOT_FOUND.value()) {
            return CommonErrorCode.NOT_FOUND;
        }
        if (status.value() == HttpStatus.METHOD_NOT_ALLOWED.value()) {
            return CommonErrorCode.METHOD_NOT_ALLOWED;
        }
        return CommonErrorCode.INVALID_REQUEST;
    }

    private static ApiErrorResponse body(ErrorCode code) {
        return new ApiErrorResponse(code.code(), code.message(), MDC.get(RequestIdFilter.MDC_KEY));
    }
}
