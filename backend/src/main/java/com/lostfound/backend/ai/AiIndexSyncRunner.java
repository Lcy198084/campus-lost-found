package com.lostfound.backend.ai;

import com.lostfound.backend.entity.LostItem;
import com.lostfound.backend.entity.SeekPost;
import com.lostfound.backend.repository.LostItemRepository;
import com.lostfound.backend.repository.SeekPostRepository;
import com.lostfound.backend.service.LostItemService;
import com.lostfound.backend.service.SeekPostService;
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
 * 后端启动时全量同步失物与寻物，运行中若发现索引为空也会自动重建。
 */
@Component
public class AiIndexSyncRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AiIndexSyncRunner.class);
    private static final int BATCH_SIZE = 50;

    private final LostItemRepository lostItemRepository;
    private final SeekPostRepository seekPostRepository;
    private final LostItemService lostItemService;
    private final SeekPostService seekPostService;
    private final AiClient aiClient;

    public AiIndexSyncRunner(LostItemRepository lostItemRepository, SeekPostRepository seekPostRepository,
                             LostItemService lostItemService, SeekPostService seekPostService,
                             AiClient aiClient) {
        this.lostItemRepository = lostItemRepository;
        this.seekPostRepository = seekPostRepository;
        this.lostItemService = lostItemService;
        this.seekPostService = seekPostService;
        this.aiClient = aiClient;
    }

    @Override
    public void run(ApplicationArguments args) {
        syncAll();
    }

    @Scheduled(initialDelay = 60000, fixedDelay = 60000)
    public void rebuildIfIndexLost() {
        if (indexHealthy()) {
            return;
        }
        log.info("检测到 AI 索引为空，开始全量重建");
        syncAll();
    }

    private boolean indexHealthy() {
        var items = aiClient.indexedItemCount();
        var seeks = aiClient.indexedSeekCount();
        if (items.isEmpty() || seeks.isEmpty()) {
            return true;
        }
        long lostTotal = lostItemRepository.count();
        long seekTotal = seekPostRepository.count();
        return (lostTotal == 0 || items.get() > 0) && (seekTotal == 0 || seeks.get() > 0);
    }

    private void syncAll() {
        syncLostItems();
        syncSeekPosts();
    }

    private void syncLostItems() {
        List<LostItem> items = lostItemRepository.findAll();
        batch(items, item -> lostItemService.toIndexPayload(item), aiClient::upsertItems);
    }

    private void syncSeekPosts() {
        List<SeekPost> posts = seekPostRepository.findAll();
        batch(posts, post -> seekPostService.toIndexPayload(post), aiClient::upsertSeeks);
    }

    private <T> void batch(List<T> rows, java.util.function.Function<T, Map<String, Object>> mapper,
                           java.util.function.Consumer<List<Map<String, Object>>> sender) {
        for (int start = 0; start < rows.size(); start += BATCH_SIZE) {
            List<Map<String, Object>> payload = rows.subList(start, Math.min(start + BATCH_SIZE, rows.size()))
                    .stream().map(mapper).toList();
            sender.accept(payload);
        }
    }
}
