package com.lostfound.backend.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SearchKeywordsTest {

    @Test
    void splitByWhitespaceAndPunctuation() {
        assertEquals(
                List.of(List.of(List.of("耳机")), List.of(List.of("白色"))),
                SearchKeywords.parse("耳机 白色"));
        assertEquals(3, SearchKeywords.parse("耳机，白色、图书馆").size());
        assertEquals(
                List.of(List.of(List.of("M205")), List.of(List.of("水杯"))),
                SearchKeywords.parse("  M205   水杯 "));
    }

    @Test
    void tokenKeepsWholeAndColorSplitAlternatives() {
        assertEquals(
                List.of(List.of(List.of("耳机白色"), List.of("白色", "耳机"))),
                SearchKeywords.parse("耳机白色"));
        assertEquals(
                List.of(List.of(List.of("耳机白"), List.of("白", "耳机"))),
                SearchKeywords.parse("耳机白"));
        assertEquals(
                List.of(List.of(List.of("白色蓝牙耳机"), List.of("白色", "蓝牙耳机"))),
                SearchKeywords.parse("白色蓝牙耳机"));
        assertEquals(
                List.of(List.of(List.of("小白鞋"), List.of("白", "小鞋"))),
                SearchKeywords.parse("小白鞋"));
    }

    @Test
    void bluetoothIsNotTreatedAsBlue() {
        assertEquals(
                List.of(List.of(List.of("蓝牙耳机"))),
                SearchKeywords.parse("蓝牙耳机"));
        assertEquals(
                List.of(List.of(List.of("黑色蓝牙耳机"), List.of("黑色", "蓝牙耳机"))),
                SearchKeywords.parse("黑色蓝牙耳机"));
    }

    @Test
    void measureWordPrefixIsStrippedAsAlternative() {
        assertEquals(
                List.of(List.of(List.of("一把钥匙"), List.of("钥匙"))),
                SearchKeywords.parse("一把钥匙"));
        assertEquals(
                List.of(List.of(List.of("一个水杯"), List.of("水杯"))),
                SearchKeywords.parse("一个水杯"));
        assertEquals(
                List.of(List.of(List.of("一张校园卡"), List.of("校园卡"))),
                SearchKeywords.parse("一张校园卡"));
        assertEquals(
                List.of(List.of(List.of("一副耳机"), List.of("耳机"))),
                SearchKeywords.parse("一副耳机"));
        assertEquals(
                List.of(List.of(List.of("一把蓝色雨伞"), List.of("蓝色", "一把雨伞"), List.of("蓝色雨伞"), List.of("蓝色", "雨伞"))),
                SearchKeywords.parse("一把蓝色雨伞"));
        // 普通物品名不应被误拆
        assertEquals(List.of(List.of(List.of("耳机"))), SearchKeywords.parse("耳机"));
        assertEquals(List.of(List.of(List.of("打包袋"))), SearchKeywords.parse("打包袋"));
    }

    @Test
    void blankAndPlainKeywords() {
        assertTrue(SearchKeywords.parse("  ").isEmpty());
        assertTrue(SearchKeywords.parse(null).isEmpty());
        assertEquals(List.of(List.of(List.of("校园卡"))), SearchKeywords.parse("校园卡"));
        assertEquals(List.of(List.of(List.of("白色"))), SearchKeywords.parse("白色"));
    }
}
