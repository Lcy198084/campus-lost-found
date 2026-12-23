package com.lostfound.backend.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SearchKeywordsTest {

    @Test
    void splitByWhitespaceAndPunctuation() {
        assertEquals(List.of("耳机", "白色"), SearchKeywords.split("耳机 白色"));
        assertEquals(List.of("耳机", "白色", "图书馆"), SearchKeywords.split("耳机，白色、图书馆"));
        assertEquals(List.of("M205", "水杯"), SearchKeywords.split("  M205   水杯 "));
    }

    @Test
    void splitColorGluedToItemName() {
        assertEquals(List.of("耳机", "白色"), SearchKeywords.split("耳机白色"));
        assertEquals(List.of("白色", "蓝牙耳机"), SearchKeywords.split("白色蓝牙耳机"));
        assertEquals(List.of("黑色", "耐克手套"), SearchKeywords.split("黑色耐克手套"));
    }

    @Test
    void blankAndPlainKeywords() {
        assertTrue(SearchKeywords.split("  ").isEmpty());
        assertTrue(SearchKeywords.split(null).isEmpty());
        assertEquals(List.of("校园卡"), SearchKeywords.split("校园卡"));
        assertEquals(List.of("白色"), SearchKeywords.split("白色"));
    }
}
