package com.lostfound.backend.ai;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lostfound.backend.config.AppProperties;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AiClientTest {

    private AiClient createClient() {
        AppProperties properties = new AppProperties();
        properties.getAi().setBaseUrl("http://127.0.0.1:1");
        return new AiClient(properties);
    }

    @Test
    void unavailableServiceDoesNotThrow() {
        AiClient client = createClient();

        assertDoesNotThrow(() -> client.upsertItems(List.of(Map.of("id", 1, "title", "测试"))));
        assertDoesNotThrow(() -> client.deleteItem(1L));
        assertTrue(client.match("蓝色水杯", null, 5).isEmpty());
        assertTrue(client.indexedItemCount().isEmpty());
    }
}
