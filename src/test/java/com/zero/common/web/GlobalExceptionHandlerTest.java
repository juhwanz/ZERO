package com.zero.common.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.zero.common.error.BusinessException;
import com.zero.common.error.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new TestController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .addFilters(new RequestIdFilter())
            .build();

    @Test
    void 비즈니스_예외는_오류_코드의_상태와_형식으로_응답한다() throws Exception {
        mvc.perform(get("/business").header(RequestIdFilter.HEADER, "req-1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TEST_CONFLICT"))
                .andExpect(jsonPath("$.message").value("테스트 충돌"))
                .andExpect(jsonPath("$.requestId").value("req-1"));
    }

    @Test
    void 예상하지_못한_예외는_내부_정보_없이_500으로_응답한다() throws Exception {
        mvc.perform(get("/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("일시적인 오류가 발생했습니다."));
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

    @RestController
    static class TestController {

        @GetMapping("/business")
        String business() {
            throw new BusinessException(TestErrorCode.TEST_CONFLICT);
        }

        @GetMapping("/unexpected")
        String unexpected() {
            throw new IllegalStateException("secret detail");
        }
    }
}
