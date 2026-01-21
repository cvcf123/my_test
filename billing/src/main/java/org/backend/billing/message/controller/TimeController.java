package org.backend.billing.message.controller;

import java.util.Map;

import org.backend.billing.common.ApiResponse;
import org.backend.billing.message.dto.request.TimeUpdateRequest;
import org.backend.billing.message.service.MessageService;
import org.backend.billing.message.service.TimeService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/messages/time")
public class TimeController {

    private final TimeService timeService;
    private final MessageService messageService;

    public TimeController(TimeService timeService, MessageService messageService) {
        this.timeService = timeService;
        this.messageService = messageService;
    }

    // 1) 금지시간 조회 (유저별)
    @GetMapping("/users/{userId}/dnd")
    public ApiResponse<Map<String, Object>> getDnd(@PathVariable("userId") Long userId) {
        return ApiResponse.ok(timeService.get(userId));
    }

    // 2) 금지시간 설정 (유저별)
    @PutMapping("/users/{userId}/dnd")
    public ApiResponse<Map<String, Object>> updateDnd(
            @PathVariable("userId") Long userId,
            @RequestBody TimeUpdateRequest req
    ) {
        return ApiResponse.ok(timeService.update(userId, req));
    }

    // 3) 금지시간 ON (유저별)
    @PostMapping("/users/{userId}/dnd/enable")
    public ApiResponse<Map<String, Object>> enable(@PathVariable("userId") Long userId) {
        return ApiResponse.ok(timeService.enable(userId));
    }

    // 4) 금지시간 OFF (유저별)
    @PostMapping("/users/{userId}/dnd/disable")
    public ApiResponse<Map<String, Object>> disable(@PathVariable("userId") Long userId) {
        return ApiResponse.ok(timeService.disable(userId));
    }

    // 5) 유저별 QUEUED 상태 건수 (DB 기준)
    @GetMapping("/users/{userId}/dnd/queue")
    public ApiResponse<Map<String, Object>> queueStatus(@PathVariable("userId") Long userId) {
        return ApiResponse.ok(messageService.queueStatusByUser(userId));
    }

    // 6) disable 후 flush (유저별)
    @PostMapping("/users/{userId}/dnd/release-and-flush")
    public ApiResponse<Map<String, Object>> releaseAndFlush(@PathVariable("userId") Long userId) {
        timeService.disable(userId);
        return ApiResponse.ok(messageService.flushQueuedByUser(userId));
    }

    // 7) flush only (유저별)
    @PostMapping("/users/{userId}/dnd/flush")
    public ApiResponse<Map<String, Object>> flushOnly(@PathVariable("userId") Long userId) {
        if (timeService.isDndNow(userId)) {
            Map<String, Object> status = messageService.queueStatusByUser(userId);
            long queuedLeft = ((Number) status.get("queuedCount")).longValue();

            return ApiResponse.ok(Map.of(
                    "userId", userId,
                    "flushed", 0,
                    "queuedLeft", queuedLeft,
                    "message", "DND is still active. Disable DND before flushing."
            ));
        }

        return ApiResponse.ok(messageService.flushQueuedByUser(userId));
    }

    // 8) (검증) 금지시간 중 차단 여부 확인 (유저별)
    @GetMapping("/users/{userId}/dnd/verify-block")
    public ApiResponse<Map<String, Object>> verifyBlock(@PathVariable("userId") Long userId) {
        boolean dndNow = timeService.isDndNow(userId);

        return ApiResponse.ok(Map.of(
                "userId", userId,
                "dndNow", dndNow,
                "sendingBlocked", dndNow,
                "behavior", dndNow
                        ? "Requests will be queued (status=QUEUED)."
                        : "Requests can be sent."
        ));
    }
}