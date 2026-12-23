package com.lostfound.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.lostfound.backend.ai.AiClient;
import com.lostfound.backend.ai.AiClient.AiCandidate;
import com.lostfound.backend.common.PageResult;
import com.lostfound.backend.config.AppProperties;
import com.lostfound.backend.dto.LostItemDtos.LostItemView;
import com.lostfound.backend.dto.SearchDtos.SearchResult;
import com.lostfound.backend.dto.SeekPostDtos.SeekPostView;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;

class SearchServiceTest {

    private AiClient aiClient;
    private LostItemService lostItemService;
    private SeekPostService seekPostService;
    private SearchService service;

    @BeforeEach
    void setUp() {
        aiClient = mock(AiClient.class);
        lostItemService = mock(LostItemService.class);
        seekPostService = mock(SeekPostService.class);
        service = new SearchService(aiClient, lostItemService, seekPostService, new AppProperties());
    }

    private LostItemView lostView(long id, String title) {
        LocalDateTime now = LocalDateTime.now();
        return new LostItemView(id, 1L, "发布者", title, 2L, "电子设备", "白色", null,
                "M105", now, "描述", null, "OPEN", now, now);
    }

    private SeekPostView seekView(long id, String title) {
        LocalDateTime now = LocalDateTime.now();
        return new SeekPostView(id, 1L, "失主", title, "描述", null, "M105", now, "SEARCHING", now, now);
    }

    @Test
    void lostSearchFiltersLowScoreCandidates() {
        when(aiClient.match(anyString(), any(), anyInt())).thenReturn(Optional.of(List.of(
                new AiCandidate(1L, "白色耳机", 72.5, "名称相符", "hybrid", 0.8, 0.5),
                new AiCandidate(2L, "雨伞", 22.0, "特征有重合", "semantic", 0.4, 0.1))));
        when(lostItemService.viewsInOrder(List.of(1L, 2L)))
                .thenReturn(List.of(lostView(1L, "白色耳机"), lostView(2L, "雨伞")));

        SearchResult<LostItemView> result = service.searchLost("白色耳机", null, null, 20);

        assertFalse(result.fallback());
        assertEquals(1, result.list().size());
        assertEquals(1L, result.list().get(0).item().id());
        assertEquals(72.5, result.list().get(0).score());
    }

    @Test
    void seekSearchFiltersLowScoreCandidates() {
        when(aiClient.matchSeeks(anyString(), any(), anyInt())).thenReturn(Optional.of(List.of(
                new AiCandidate(10L, "寻找白色蓝牙耳机", 69.0, "描述相似", "hybrid", 0.8, 0.4),
                new AiCandidate(11L, "寻找雨伞", 18.0, "特征有重合", "semantic", 0.3, 0.1))));
        when(seekPostService.viewsInOrder(List.of(10L, 11L)))
                .thenReturn(List.of(seekView(10L, "寻找白色蓝牙耳机"), seekView(11L, "寻找雨伞")));

        SearchResult<SeekPostView> result = service.searchSeeks("M105 白色耳机", null, 20);

        assertFalse(result.fallback());
        assertEquals(1, result.list().size());
        assertEquals(10L, result.list().get(0).item().id());
    }

    @Test
    void fallsBackToKeywordWhenAiUnavailable() {
        when(aiClient.match(anyString(), ArgumentMatchers.anyMap(), anyInt())).thenReturn(Optional.empty());
        when(lostItemService.list(any(), any(), anyString(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(lostView(3L, "水杯")), 1L, 1, 20));

        SearchResult<LostItemView> result = service.searchLost("水杯", null, null, 20);

        assertTrue(result.fallback());
        assertEquals(1, result.list().size());
        assertNull(result.list().get(0).score());
        assertEquals(1L, result.total());
    }

    @Test
    void passesStatusFilterToAi() {
        when(aiClient.match(anyString(), ArgumentMatchers.<Map<String, Object>>any(), anyInt()))
                .thenReturn(Optional.empty());
        when(lostItemService.list(any(), any(), anyString(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(), 0L, 1, 20));

        service.searchLost("水杯", 2L, "open", 20);

        org.mockito.Mockito.verify(aiClient).match(org.mockito.ArgumentMatchers.eq("水杯"),
                org.mockito.ArgumentMatchers.argThat(filters ->
                        "OPEN".equals(filters.get("status")) && Long.valueOf(2L).equals(filters.get("category_id"))),
                org.mockito.ArgumentMatchers.eq(20));
    }
}
