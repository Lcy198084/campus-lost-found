package com.lostfound.backend.controller;

import com.lostfound.backend.common.Result;
import com.lostfound.backend.dto.MessageDtos.ConversationView;
import com.lostfound.backend.dto.MessageDtos.MessagePage;
import com.lostfound.backend.dto.MessageDtos.MessageView;
import com.lostfound.backend.dto.MessageDtos.OpenRequest;
import com.lostfound.backend.dto.MessageDtos.SendRequest;
import com.lostfound.backend.dto.MessageDtos.UnreadCount;
import com.lostfound.backend.service.MessageService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/conversations")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping
    public Result<ConversationView> open(@Valid @RequestBody OpenRequest request) {
        return Result.ok(messageService.open(request.targetUserId()));
    }

    @GetMapping
    public Result<List<ConversationView>> list() {
        return Result.ok(messageService.list());
    }

    @GetMapping("/unread-count")
    public Result<UnreadCount> unreadCount() {
        return Result.ok(new UnreadCount(messageService.unreadCount()));
    }

    @GetMapping("/{id}/messages")
    public Result<MessagePage> messages(
            @PathVariable Long id,
            @RequestParam(required = false) Long afterId,
            @RequestParam(required = false) Long beforeId) {
        return Result.ok(messageService.messages(id, afterId, beforeId));
    }

    @PostMapping("/{id}/messages")
    public Result<MessageView> send(@PathVariable Long id, @Valid @RequestBody SendRequest request) {
        return Result.ok(messageService.send(id, request.content()));
    }

    @PatchMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        messageService.markRead(id);
        return Result.ok();
    }
}
