package com.lostfound.backend.common;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 列表搜索关键词解析。
 * 按空白与标点分出多个词，每个词给出若干匹配方式：
 * 整词模糊匹配，或颜色词与剩余部分拆开后同时匹配。
 * 例如 耳机白 提供 耳机白 与 耳机 加 白 两种方式，白色蓝牙耳机 提供整词与 白色 加 蓝牙耳机 两种方式。
 * 蓝牙中的 蓝 不按颜色拆分。
 */
public final class SearchKeywords {

    private static final List<String> COLORS = List.of(
            "白色", "黑色", "蓝色", "绿色", "灰色", "粉色", "紫色", "黄色",
            "红色", "棕色", "米色", "橙色", "银色", "金色", "藏青色");

    private static final String SINGLE_COLORS = "白黑蓝红绿黄灰紫粉棕米橙银金";
    private static final String SEPARATORS = "[\\s,，、;；/|]+";
    private static final Pattern MEASURE_PREFIX = Pattern.compile(
            "^(?:[一两二三四五六七八九十百几]+|\\d+)[把个张部只副件条根串块支本顶双台瓶份](.+)$");

    private SearchKeywords() {
    }

    /**
     * 返回结构：外层为按空白与标点分出的词，每个词是若干匹配方式，每种匹配方式是必须同时成立的片段。
     */
    public static List<List<List<String>>> parse(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        List<List<List<String>>> tokens = new ArrayList<>();
        for (String raw : keyword.trim().split(SEPARATORS)) {
            String token = raw.trim();
            if (token.isEmpty()) {
                continue;
            }
            List<List<String>> alternatives = new ArrayList<>();
            alternatives.add(List.of(token));
            List<String> colorSplit = splitByColor(token);
            if (colorSplit != null) {
                alternatives.add(colorSplit);
            }
            String stripped = stripMeasureWord(token);
            if (stripped != null) {
                alternatives.add(List.of(stripped));
                List<String> strippedColorSplit = splitByColor(stripped);
                if (strippedColorSplit != null && !alternatives.contains(strippedColorSplit)) {
                    alternatives.add(strippedColorSplit);
                }
            }
            tokens.add(alternatives);
        }
        return tokens;
    }

    private static String stripMeasureWord(String token) {
        Matcher matcher = MEASURE_PREFIX.matcher(token);
        if (!matcher.matches()) {
            return null;
        }
        String rest = matcher.group(1).trim();
        return rest.isEmpty() ? null : rest;
    }

    private static List<String> splitByColor(String token) {
        for (String color : COLORS) {
            if (token.contains(color) && token.length() > color.length()) {
                String rest = token.replace(color, "").trim();
                if (!rest.isEmpty()) {
                    return List.of(color, rest);
                }
            }
        }
        if (COLORS.contains(token)) {
            return null;
        }
        for (int i = 0; i < token.length(); i++) {
            char c = token.charAt(i);
            if (SINGLE_COLORS.indexOf(c) < 0) {
                continue;
            }
            if (c == '蓝' && i + 1 < token.length() && token.charAt(i + 1) == '牙') {
                continue;
            }
            String rest = (token.substring(0, i) + token.substring(i + 1)).trim();
            if (!rest.isEmpty()) {
                return List.of(String.valueOf(c), rest);
            }
        }
        return null;
    }
}
