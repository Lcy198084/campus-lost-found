package com.lostfound.backend.controller;

import com.lostfound.backend.ai.AiClient;
import com.lostfound.backend.common.Result;
import com.lostfound.backend.config.AppProperties;
import com.lostfound.backend.repository.LostItemRepository;
import com.lostfound.backend.repository.MatchRecordRepository;
import com.lostfound.backend.repository.SeekPostRepository;
import com.lostfound.backend.repository.SysUserRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 工作台状态接口：为前端 /status 页面提供后端、AI 服务、数据库、模型下载与工作进度的实时信息。
 */
@RestController
@RequestMapping("/api/status")
public class StatusController {

    private final AppProperties properties;
    private final AiClient aiClient;
    private final LostItemRepository lostItemRepository;
    private final SeekPostRepository seekPostRepository;
    private final MatchRecordRepository matchRecordRepository;
    private final SysUserRepository userRepository;

    public StatusController(AppProperties properties, AiClient aiClient, LostItemRepository lostItemRepository,
                            SeekPostRepository seekPostRepository, MatchRecordRepository matchRecordRepository,
                            SysUserRepository userRepository) {
        this.properties = properties;
        this.aiClient = aiClient;
        this.lostItemRepository = lostItemRepository;
        this.seekPostRepository = seekPostRepository;
        this.matchRecordRepository = matchRecordRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public Result<Map<String, Object>> status() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("time", LocalDateTime.now().withNano(0).toString());

        Map<String, Object> backend = new LinkedHashMap<>();
        backend.put("ok", true);
        data.put("backend", backend);

        Map<String, Object> db = new LinkedHashMap<>();
        db.put("users", userRepository.count());
        db.put("lostItems", lostItemRepository.count());
        db.put("openItems", lostItemRepository.countByStatus("OPEN"));
        db.put("seekingPosts", seekPostRepository.countByStatus("SEARCHING"));
        db.put("matches", matchRecordRepository.count());
        data.put("db", db);

        Optional<Map<String, Object>> aiHealth = aiClient.healthRaw();
        Map<String, Object> ai = new LinkedHashMap<>();
        ai.put("reachable", aiHealth.isPresent());
        aiHealth.ifPresent(ai::putAll);
        data.put("ai", ai);

        data.put("model", modelStatus());
        data.put("progressJson", readProgress());
        return Result.ok(data);
    }

    private Map<String, Object> modelStatus() {
        Map<String, Object> model = new LinkedHashMap<>();
        Path dir = Paths.get(properties.getStatus().getModelDir()).toAbsolutePath().normalize();
        long bytes = 0;
        boolean weightsReady = false;
        int fileCount = 0;
        if (Files.isDirectory(dir)) {
            try (Stream<Path> stream = Files.walk(dir)) {
                for (Path path : (Iterable<Path>) stream::iterator) {
                    if (!Files.isRegularFile(path)) {
                        continue;
                    }
                    if (path.getFileName().toString().endsWith(".incomplete")) {
                        continue;
                    }
                    fileCount++;
                    bytes += Files.size(path);
                    if (path.getFileName().toString().equals("model.safetensors")) {
                        weightsReady = Files.size(path) > 1024L * 1024 * 1024;
                    }
                }
            } catch (IOException ignored) {
                // 读取目录失败时按未就绪处理
            }
        }
        long expected = Math.max(properties.getStatus().getExpectedModelBytes(), 1L);
        model.put("dir", dir.toString());
        model.put("downloadedBytes", bytes);
        model.put("expectedBytes", expected);
        model.put("percent", Math.min(100, Math.round(bytes * 1000.0 / expected) / 10.0));
        model.put("fileCount", fileCount);
        model.put("ready", weightsReady);
        return model;
    }

    private String readProgress() {
        Path file = Paths.get(properties.getStatus().getProgressFile()).toAbsolutePath().normalize();
        if (!Files.isRegularFile(file)) {
            return "{}";
        }
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "{}";
        }
    }
}
