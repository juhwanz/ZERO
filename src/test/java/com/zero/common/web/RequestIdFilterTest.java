package com.zero.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();

    @Test
    void 헤더가_없으면_새_ID를_만들어_MDC와_응답에_넣는다() throws Exception {
        AtomicReference<String> seen = new AtomicReference<>();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(new MockHttpServletRequest(), response, chainCapturing(seen));

        assertThat(seen.get()).isNotBlank();
        assertThat(response.getHeader(RequestIdFilter.HEADER)).isEqualTo(seen.get());
    }

    @Test
    void 안전한_형식의_헤더는_그대로_이어_쓴다() throws Exception {
        AtomicReference<String> seen = new AtomicReference<>();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(RequestIdFilter.HEADER, "client-req_123");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, chainCapturing(seen));

        assertThat(seen.get()).isEqualTo("client-req_123");
        assertThat(response.getHeader(RequestIdFilter.HEADER)).isEqualTo("client-req_123");
    }

    @Test
    void 개행이_섞인_헤더는_버리고_새_ID를_만든다() throws Exception {
        AtomicReference<String> seen = new AtomicReference<>();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(RequestIdFilter.HEADER, "abc\nFAKE LOG LINE");

        filter.doFilter(request, new MockHttpServletResponse(), chainCapturing(seen));

        assertThat(seen.get()).doesNotContain("\n").isNotEqualTo("abc\nFAKE LOG LINE");
    }

    @Test
    void 요청이_끝나면_MDC를_비운다() throws Exception {
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), new MockFilterChain());

        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
    }

    private static MockFilterChain chainCapturing(AtomicReference<String> seen) {
        return new MockFilterChain(new jakarta.servlet.http.HttpServlet() {
            @Override
            protected void service(
                    jakarta.servlet.http.HttpServletRequest req, jakarta.servlet.http.HttpServletResponse res) {
                seen.set(MDC.get(RequestIdFilter.MDC_KEY));
            }
        });
    }
}
