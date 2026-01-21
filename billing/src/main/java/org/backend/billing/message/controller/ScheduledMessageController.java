package org.backend.billing.message.controller;

import java.util.List;
import java.util.Map;

import org.backend.billing.common.ApiResponse;
import org.backend.billing.message.service.MessageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/messages/scheduled")
public class ScheduledMessageController {

    private final MessageService messageService;

    public ScheduledMessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    // 예약 발송 목록
    @GetMapping
    public ApiResponse<List<Map<String, Object>>> scheduledList() {
        return ApiResponse.ok(messageService.scheduledList());
    }

    // 금지시간(DND) 큐 flush
    @PostMapping("/dnd/flush")
    public ApiResponse<Map<String, Object>> flushDndQueue() {
        return ApiResponse.ok(messageService.flushDndQueue());
    }
}
