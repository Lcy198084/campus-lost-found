package com.lostfound.backend.ai;

import com.lostfound.backend.entity.LostItem;
import com.lostfound.backend.repository.LostItemRepository;
import com.lostfound.backend.service.LostItemService;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * AI 服务的向量索引保存在内存中，重启后会丢失。
 * 后端启动时全量同步一次，运行中若发现 AI 索引为空也会自动重建。
 */
@Component
public class AiIndexSyncRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AiIndexSyncRunner.class);
    private static final int BATCH_SIZE = 50;

    private final LostItemRepository lostItemRepository;
    private final LostItemService lostItemService;
    private final AiClient aiClient;

    public AiIndexSyncRunner(LostItemRepository lostItemRepository, LostItemService lostItemService,
                             AiClient aiClient) {
        this.lostItemRepository = lostItemRepository;
        this.lostItemService = lostItemService;
        this.aiClient = aiClient;
    }

    @Override
    public void run(ApplicationArguments args) {
        syncAllIndexableItems();
    }

    @Scheduled(initialDelay = 60000, fixedDelay = 60000)
    public void rebuildIfIndexLost() {
        var indexed = aiClient.indexedItemCount();
        if (indexed.isEmpty() || indexed.get() > 0) {
            return;
        }
        log.info("检测到 AI 索引为空，开始全量重建");
        syncAllIndexableItems();
    }

    private void syncAllIndexableItems() {
        List<LostItem> items = lostItemRepository.findAll().stream()
                .filter(item -> "OPEN".equals(item.getStatus()) || "CLAIMING".equals(item.getStatus()))
                .toList();
        if (items.isEmpty()) {
            return;
        }
        for (int start = 0; start < items.size(); start += BATCH_SIZE) {
            List<Map<String, Object>> payload = items.subList(start, Math.min(start + BATCH_SIZE, items.size()))
                    .stream()
                    .map(lostItemService::toIndexPayload)
                    .toList();
            aiClient.upsertItems(payload);
        }
    }
}
