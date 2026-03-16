package com.seckillmall.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class TraceIdFilterTest {
  private final TraceIdFilter traceIdFilter = new TraceIdFilter();

  @Test
  void shouldUseExistingTraceIdHeader() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain filterChain = new MockFilterChain();
    request.addHeader(TraceIdFilter.TRACE_ID_HEADER, "trace-demo-001");

    traceIdFilter.doFilter(request, response, filterChain);

    assertEquals("trace-demo-001", response.getHeader(TraceIdFilter.TRACE_ID_HEADER));
    assertNull(MDC.get(TraceIdFilter.TRACE_ID_KEY));
  }

  @Test
  void shouldGenerateTraceIdWhenHeaderMissing() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();
    MockFilterChain filterChain = new MockFilterChain();

    traceIdFilter.doFilter(request, response, filterChain);

    String traceId = response.getHeader(TraceIdFilter.TRACE_ID_HEADER);
    assertFalse(traceId == null || traceId.isBlank());
    assertNull(MDC.get(TraceIdFilter.TRACE_ID_KEY));
  }
}
