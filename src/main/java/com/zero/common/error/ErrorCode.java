package com.zero.common.error;

import org.springframework.http.HttpStatus;

/**
 * 오류 코드. 모듈마다 이 인터페이스를 구현한 enum을 둔다(예: PaymentErrorCode).
 * code는 대문자 스네이크 케이스이며 API 응답에 그대로 나간다.
 */
public interface ErrorCode {

    String code();

    HttpStatus status();

    String message();
}
