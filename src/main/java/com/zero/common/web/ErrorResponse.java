package com.zero.common.web;

/** 모든 오류 응답의 형식. requestId로 서버 로그를 찾을 수 있다. */
public record ErrorResponse(String code, String message, String requestId) {}
