package com.lostfound.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.common.GlobalExceptionHandler;
import com.lostfound.backend.dto.SeekPostDtos.MatchView;
import com.lostfound.backend.service.SeekPostService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SeekPostControllerTest {

    private SeekPostService seekPostService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        seekPostService = mock(SeekPostService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new SeekPostController(seekPostService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void feedbackReturnsUpdatedMatch() throws Exception {
        MatchView view = new MatchView(33L, 8L, 88L, "充电宝", "图书馆", "OPEN",
                new BigDecimal("90.00"), "名称相符", "hybrid", "USEFUL", LocalDateTime.now());
        when(seekPostService.feedback(8L, 33L, "USEFUL")).thenReturn(view);

        mockMvc.perform(post("/api/seek-posts/8/matches/33/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feedback\":\"USEFUL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.feedback").value("USEFUL"));

        verify(seekPostService).feedback(8L, 33L, "USEFUL");
    }

    @Test
    void blankFeedbackRejectedByValidation() throws Exception {
        mockMvc.perform(post("/api/seek-posts/8/matches/33/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feedback\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        verify(seekPostService, never()).feedback(any(), any(), any());
    }

    @Test
    void nonOwnerFeedbackReturns403() throws Exception {
        when(seekPostService.feedback(8L, 33L, "USEFUL"))
                .thenThrow(BusinessException.forbidden("无权操作该寻物帖"));

        mockMvc.perform(post("/api/seek-posts/8/matches/33/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feedback\":\"USEFUL\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        verify(seekPostService).feedback(eq(8L), eq(33L), eq("USEFUL"));
    }
}
