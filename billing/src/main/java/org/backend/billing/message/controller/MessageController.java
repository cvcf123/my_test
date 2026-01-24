package org.backend.billing.message.controller;
import java.util.List;
import java.util.Map;

import org.backend.billing.common.ApiResponse;
import org.backend.billing.message.dto.request.SendEmailRequest;
import org.backend.billing.message.dto.request.SendPhoneRequest;
import org.backend.billing.message.service.MessageService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/messages")
public class MessageController {

    private final MessageService messageService;
    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    // ✅ 요구사항 1번: mock send (큐에 넣고 워커가 처리)
    @PostMapping("/mock/email")
    public ApiResponse<Map<String, Object>> sendEmailMock(@RequestBody SendEmailRequest req) {
        return ApiResponse.ok(messageService.sendEmailMock(req));
    }

    @PostMapping("/mock/sms")
    public ApiResponse<Map<String, Object>> sendSmsMock(@RequestBody SendPhoneRequest req) {
        return ApiResponse.ok(messageService.sendSmsMock(req));
    }

    // ✅ 프론트 3번: 목록
    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "channel", required = false) String channel,
            @RequestParam(name = "q", required = false) String q
    ) {
        return ApiResponse.ok(messageService.list(status, channel, q));
    }

    // ✅ 프론트 4번: 상세
    @GetMapping("/{messageId}")
    public ApiResponse<Map<String, Object>> getMessage(
            @PathVariable("messageId") Long messageId
    ) {
        return ApiResponse.ok(messageService.getMessage(messageId));
    }
}