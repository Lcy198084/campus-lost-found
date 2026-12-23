package com.lostfound.backend.common;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 列表搜索关键词拆分：按空白与标点分词，并把紧贴颜色词的组合词拆开。
 * 例如 耳机白色 拆为 耳机 与 白色，白色蓝牙耳机 拆为 白色 与 蓝牙耳机。
 */
public final class SearchKeywords {

    private static final List<String> COLORS = List.of(
            "白色", "黑色", "蓝色", "绿色", "灰色", "粉色", "紫色", "黄色",
            "红色", "棕色", "米色", "橙色", "银色", "金色", "藏青色");

    private static final String SEPARATORS = "[\\s,，、;；/|]+";

    private SearchKeywords() {
    }

    public static List<String> split(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        Set<String> terms = new LinkedHashSet<>();
        for (String raw : keyword.trim().split(SEPARATORS)) {
            String token = raw.trim();
            if (token.isEmpty()) {
                continue;
            }
            List<String> parts = splitColor(token);
            if (parts.isEmpty()) {
                terms.add(token);
            } else {
                terms.addAll(parts);
            }
        }
        return new ArrayList<>(terms);
    }

    private static List<String> splitColor(String token) {
        for (String color : COLORS) {
            int index = token.indexOf(color);
            if (index >= 0 && token.length() > color.length()) {
                String rest = token.replace(color, "").trim();
                if (rest.isEmpty()) {
                    continue;
                }
                if (index == 0) {
                    return List.of(color, rest);
                }
                return List.of(rest, color);
            }
        }
        return List.of();
    }
}
