package com.zero.common.error;

/**
 * 요청을 처리할 수 없는 비즈니스 오류. 전역 핸들러가 ErrorCode의 상태와 코드로 응답한다.
 * 결제 거절(잔액 부족, 계좌 정지 등)은 예외가 아니라 정상 응답(DECLINED + 사유)이다.
 */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.message());
        this.errorCode = errorCode;
    }

    public BusinessException(ErrorCode errorCode, String detail) {
        super(errorCode.message() + " " + detail);
        this.errorCode = errorCode;
    }

    public ErrorCode errorCode() {
        return errorCode;
    }
}
