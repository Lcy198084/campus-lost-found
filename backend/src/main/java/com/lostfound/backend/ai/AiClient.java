package com.lostfound.backend.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.lostfound.backend.config.AppProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 调用 Python AI 服务的客户端。AI 服务不可用时降级记日志，不影响业务主流程。
 */
@Component
public class AiClient {

    private static final Logger log = LoggerFactory.getLogger(AiClient.class);

    private final RestClient restClient;

    public AiClient(AppProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(60));
        this.restClient = RestClient.builder()
                .baseUrl(properties.getAi().getBaseUrl())
                .requestFactory(factory)
                .build();
    }

    public void upsertItems(List<Map<String, Object>> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        try {
            restClient.post()
                    .uri("/api/index/items")
                    .body(Map.of("items", items))
                    .retrieve()
                    .toBodilessEntity();
            log.info("已同步 {} 条失物到 AI 索引", items.size());
        } catch (Exception e) {
            log.warn("同步 AI 索引失败，已跳过 err={}", e.getMessage());
        }
    }

    public void deleteItem(Long itemId) {
        try {
            restClient.delete()
                    .uri("/api/index/items/{id}", itemId)
                    .retrieve()
                    .toBodilessEntity();
            log.info("已从 AI 索引移除失物 id={}", itemId);
        } catch (Exception e) {
            log.warn("从 AI 索引移除失物失败，已跳过 id={} err={}", itemId, e.getMessage());
        }
    }

    public void upsertSeeks(List<Map<String, Object>> seeks) {
        if (seeks == null || seeks.isEmpty()) {
            return;
        }
        try {
            restClient.post()
                    .uri("/api/index/seeks")
                    .body(Map.of("items", seeks))
                    .retrieve()
                    .toBodilessEntity();
            log.info("已同步 {} 条寻物到 AI 索引", seeks.size());
        } catch (Exception e) {
            log.warn("同步寻物 AI 索引失败，已跳过 err={}", e.getMessage());
        }
    }

    public void deleteSeek(Long seekId) {
        try {
            restClient.delete()
                    .uri("/api/index/seeks/{id}", seekId)
                    .retrieve()
                    .toBodilessEntity();
            log.info("已从 AI 索引移除寻物 id={}", seekId);
        } catch (Exception e) {
            log.warn("从 AI 索引移除寻物失败，已跳过 id={} err={}", seekId, e.getMessage());
        }
    }

    /**
     * 调用失物匹配接口。返回 empty 表示 AI 服务不可用，调用方不应据此清空已有匹配结果。
     */
    public Optional<List<AiCandidate>> match(String query, Map<String, Object> filters, int topK) {
        return matchByPath("/api/match", query, filters, topK);
    }

    /**
     * 调用寻物匹配接口，用于失主与拾到者双向的语义搜索。
     */
    public Optional<List<AiCandidate>> matchSeeks(String query, Map<String, Object> filters, int topK) {
        return matchByPath("/api/match/seeks", query, filters, topK);
    }

    private Optional<List<AiCandidate>> matchByPath(String path, String query, Map<String, Object> filters, int topK) {
        try {
            Map<String, Object> body = new java.util.HashMap<>();
            body.put("query", query);
            body.put("top_k", topK);
            if (filters != null && !filters.isEmpty()) {
                body.put("filters", filters);
            }
            AiResponse<MatchData> response = restClient.post()
                    .uri(path)
                    .body(body)
                    .retrieve()
                    .body(new ParameterizedTypeReference<AiResponse<MatchData>>() {
                    });
            if (response == null || response.data() == null || response.data().candidates() == null) {
                return Optional.of(Collections.emptyList());
            }
            return Optional.of(response.data().candidates());
        } catch (Exception e) {
            log.warn("调用 AI 匹配失败 path={} err={}", path, e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * 读取 AI 服务当前索引数量，用于发现 AI 服务重启后索引丢失的情况。
     */
    public Optional<Integer> indexedItemCount() {
        return indexedCount("indexed_items");
    }

    public Optional<Integer> indexedSeekCount() {
        return indexedCount("indexed_seeks");
    }

    private Optional<Integer> indexedCount(String key) {
        try {
            HealthResponse response = restClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(HealthResponse.class);
            if (response == null || response.data() == null) {
                return Optional.empty();
            }
            Integer value = "indexed_seeks".equals(key) ? response.data().indexed_seeks() : response.data().indexed_items();
            return value == null ? Optional.empty() : Optional.of(value);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /**
     * 读取 AI 服务 /health 的完整返回，供状态面板展示。
     */
    public Optional<Map<String, Object>> healthRaw() {
        try {
            AiResponse<Map<String, Object>> response = restClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(new ParameterizedTypeReference<AiResponse<Map<String, Object>>>() {
                    });
            if (response == null || response.data() == null) {
                return Optional.empty();
            }
            return Optional.of(response.data());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AiResponse<T>(int code, String message, T data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MatchData(List<AiCandidate> candidates) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AiCandidate(
            @JsonProperty("item_id") Long itemId,
            String title,
            Double score,
            String reason,
            String source,
            @JsonProperty("semantic_score") Double semanticScore,
            @JsonProperty("keyword_score") Double keywordScore) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record HealthResponse(int code, String message, HealthData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record HealthData(Integer indexed_items, Integer indexed_seeks) {
    }
}
