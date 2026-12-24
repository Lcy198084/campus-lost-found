package com.lostfound.backend.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lostfound.backend.common.GlobalExceptionHandler;
import com.lostfound.backend.dto.SearchDtos.SearchResult;
import com.lostfound.backend.service.SearchService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SearchControllerTest {

    private SearchService searchService;
    private ValueOperations<String, String> valueOperations;
    private MockMvc mockMvc;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        searchService = mock(SearchService.class);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(1L);
        mockMvc = MockMvcBuilders.standaloneSetup(new SearchController(searchService, redisTemplate))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void missingQueryReturns400() throws Exception {
        mockMvc.perform(get("/api/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void invalidTypeReturns400() throws Exception {
        mockMvc.perform(get("/api/search").param("type", "unknown").param("query", "水杯"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("搜索类型不合法"));
    }

    @Test
    void lossSearchDelegatesAndReturnsOk() throws Exception {
        when(searchService.searchLost("水杯", null, null, 20))
                .thenReturn(new SearchResult<>(List.of(), 0, false));

        mockMvc.perform(get("/api/search").param("query", "水杯"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.fallback").value(false));

        verify(searchService).searchLost("水杯", null, null, 20);
    }

    @Test
    void seekTypeCallsSeekSearch() throws Exception {
        when(searchService.searchSeeks("耳机", "SEARCHING", 5))
                .thenReturn(new SearchResult<>(List.of(), 0, false));

        mockMvc.perform(get("/api/search")
                        .param("type", "seek")
                        .param("query", "耳机")
                        .param("status", "SEARCHING")
                        .param("size", "5"))
                .andExpect(status().isOk());

        verify(searchService).searchSeeks("耳机", "SEARCHING", 5);
    }

    @Test
    void rateLimitedRequestReturns400() throws Exception {
        when(valueOperations.increment(anyString())).thenReturn(61L);

        mockMvc.perform(get("/api/search").param("query", "水杯"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("搜索过于频繁，请稍后再试"));
    }

    @Test
    void redisFailureDoesNotBlockSearch() throws Exception {
        when(valueOperations.increment(anyString())).thenThrow(new RuntimeException("redis down"));
        when(searchService.searchLost("水杯", null, null, 20))
                .thenReturn(new SearchResult<>(List.of(), 0, false));

        mockMvc.perform(get("/api/search").param("query", "水杯"))
                .andExpect(status().isOk());
    }
}
