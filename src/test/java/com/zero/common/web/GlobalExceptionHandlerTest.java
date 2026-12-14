package com.zero.common.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.zero.common.error.BusinessException;
import com.zero.common.error.ErrorCode;
import com.zero.support.IntegrationTest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 실제 애플리케이션 설정(필터, 전역 핸들러) 그대로 오류 응답을 확인한다. */
@AutoConfigureMockMvc
@Import(GlobalExceptionHandlerTest.TestController.class)
class GlobalExceptionHandlerTest extends IntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void 비즈니스_예외는_오류_코드의_상태와_형식으로_응답한다() throws Exception {
        mvc.perform(get("/test/business").header(RequestIdFilter.HEADER, "req-1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEST_CONFLICT"))
                .andExpect(jsonPath("$.message").value("테스트 충돌"))
                .andExpect(jsonPath("$.requestId").value("req-1"));
    }

    @Test
    void 예상하지_못한_예외는_내부_정보_없이_500으로_응답한다() throws Exception {
        mvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("일시적인 오류가 발생했습니다."));
    }

    @Test
    void 없는_경로는_404로_응답한다() throws Exception {
        mvc.perform(get("/test/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void 허용하지_않는_메서드는_405와_Allow_헤더로_응답한다() throws Exception {
        mvc.perform(get("/test/orders"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "POST"))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void 필수_헤더가_없으면_400으로_응답한다() throws Exception {
        mvc.perform(post("/test/orders").param("amount", "1000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void 파라미터_형식이_틀리면_400으로_응답한다() throws Exception {
        mvc.perform(post("/test/orders").header("Idempotency-Key", "k-1").param("amount", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void 본문_검증에_실패하면_400으로_응답한다() throws Exception {
        mvc.perform(post("/test/validated")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": -1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void 본문이_JSON이_아니면_400으로_응답한다() throws Exception {
        mvc.perform(post("/test/validated")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void 원시_타입_필드가_null이면_400으로_응답한다() throws Exception {
        mvc.perform(post("/test/count").contentType(MediaType.APPLICATION_JSON).content("{\"count\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void 원시_타입_필드가_없으면_400으로_응답한다() throws Exception {
        mvc.perform(post("/test/count").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    enum TestErrorCode implements ErrorCode {
        TEST_CONFLICT;

        @Override
        public String code() {
            return name();
        }

        @Override
        public HttpStatus status() {
            return HttpStatus.CONFLICT;
        }

        @Override
        public String message() {
            return "테스트 충돌";
        }
    }

    record TestRequest(@Positive long amount) {}

    record CountRequest(long count) {}

    @RestController
    static class TestController {

        @GetMapping("/test/business")
        String business() {
            throw new BusinessException(TestErrorCode.TEST_CONFLICT);
        }

        @GetMapping("/test/unexpected")
        String unexpected() {
            throw new IllegalStateException("secret detail");
        }

        @PostMapping("/test/orders")
        String orders(@RequestHeader("Idempotency-Key") String key, @RequestParam long amount) {
            return "ok";
        }

        @PostMapping("/test/count")
        long count(@RequestBody CountRequest request) {
            return request.count();
        }

        @PostMapping("/test/validated")
        String validated(@Valid @RequestBody TestRequest request) {
            return "ok";
        }
    }
}
