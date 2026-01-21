package org.backend.billing.message.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.backend.billing.common.exception.ApiException;
import org.backend.billing.common.exception.ErrorCode;
import org.backend.billing.message.dto.request.MessageSendRequest;
import org.backend.billing.message.dto.request.ResendRequest;
import org.backend.billing.message.dto.request.SendEmailRequest;
import org.backend.billing.message.dto.request.SendPhoneRequest;
import org.backend.billing.message.dto.request.TemplatePreviewRequest;
import org.backend.billing.message.entity.AttemptEntity;
import org.backend.billing.message.entity.Channel;
import org.backend.billing.message.entity.DedupeEntity;
import org.backend.billing.message.entity.MessageConfigEntity;
import org.backend.billing.message.entity.MessageEntity;
import org.backend.billing.message.entity.MessageStatus;
import org.backend.billing.message.repository.AttemptRepository;
import org.backend.billing.message.repository.DedupeRepository;
import org.backend.billing.message.repository.MessageConfigRepository;
import org.backend.billing.message.repository.MessageRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final AttemptRepository attemptRepository;
    private final DedupeRepository dedupeRepository;
    private final MessageConfigRepository configRepository;

    private final TimeService timeService;
    private final TemplateService templateService;

    public MessageService(
            MessageRepository messageRepository,
            AttemptRepository attemptRepository,
            DedupeRepository dedupeRepository,
            TimeService timeService,
            TemplateService templateService,
            MessageConfigRepository configRepository
    ) {
        this.messageRepository = messageRepository;
        this.attemptRepository = attemptRepository;
        this.dedupeRepository = dedupeRepository;
        this.timeService = timeService;
        this.templateService = templateService;
        this.configRepository = configRepository;
    }

    // =========================
    // Mock 발송
    // =========================
    @Transactional
    public Map<String, Object> sendSmsMock(SendPhoneRequest req) {
        dedupe(req.clientRequestId());

        MessageEntity m = newMessage(
                null, Channel.SMS, req.phone(),
                null, Map.of(), null, req.content(), null
        );
        m = messageRepository.save(m);

        sendWithRetry(m.getId(), false);
        return Map.of("messageId", m.getId(), "status", m.getStatus().name());
    }
    
    @Transactional
    public Map<String, Object> sendByType(String type, MessageSendRequest req) {
        String ch = type.toUpperCase();
        MessageSendRequest fixed = new MessageSendRequest(
                req.userId(), ch, req.destination(), req.templateId(), req.variables(), req.scheduledAt()
        );
        return createSend(fixed);
    }
    
    @Transactional
    public Map<String, Object> emailErrorTest(SendEmailRequest req) {
        return sendEmailMock(req); // 어차피 sendWithRetry에서 1% 실패 확률이 반영됨
    }
    
    @Transactional
    public Map<String, Object> flushDndQueue() {
        if (timeService.isDndNow( /* userId가 없으면 전체 flush는 애매 */ null )) {
            // 이 구조면 전체 유저 DND 체크가 불가함
        }
        int moved = 0;
        var queued = messageRepository.findByStatusOrderByCreatedAtAsc(MessageStatus.QUEUED);
        for (MessageEntity m : queued) {
            Long userId = m.getUserId();
            if (userId != null && timeService.isDndNow(userId)) continue;
            sendWithRetry(m.getId(), m.getChannel() == Channel.EMAIL);
            moved++;
        }
        long left = messageRepository.countByStatus(MessageStatus.QUEUED);
        return Map.of("flushed", moved, "queuedLeft", left);
    }

    @Transactional
    public Map<String, Object> sendEmailMock(SendEmailRequest req) {
        dedupe(req.clientRequestId());

        MessageEntity m = newMessage(
                null, Channel.EMAIL, req.email(),
                null, Map.of(), req.subject(), req.content(), null
        );
        m = messageRepository.save(m);

        sendWithRetry(m.getId(), true);
        return Map.of("messageId", m.getId(), "status", m.getStatus().name());
    }

    // =========================
    // 메시지 생성
    // =========================
    @Transactional
    public Map<String, Object> createSend(MessageSendRequest req) {
        Channel ch = Channel.valueOf(req.channel().toUpperCase());

        String subject = null;
        String content;

        if (req.templateId() != null) {
            var preview = templateService.preview(
                    new TemplatePreviewRequest(req.templateId(), req.variables())
            );
            subject = preview.get("subject");
            content = preview.get("body");
        } else {
            content = req.variables() != null ? req.variables().toString() : "";
        }

        MessageEntity m = newMessage(
                req.userId(),
                ch,
                req.destination(),
                req.templateId(),
                req.variables() == null ? Map.of() : req.variables(),
                subject,
                content,
                req.scheduledAt()
        );

        if (req.scheduledAt() != null) {
            m.setStatus(MessageStatus.SCHEDULED);
        }

        m = messageRepository.save(m);

        if (req.scheduledAt() == null) {
            sendWithRetry(m.getId(), ch == Channel.EMAIL);
        }

        return Map.of("messageId", m.getId(), "status", m.getStatus().name());
    }

    // =========================
    // 조회
    // =========================
    @Transactional(readOnly = true)
    public Map<String, Object> getUserStatus(Long userId) {
        return Map.of(
                "userId", userId,
                "total", messageRepository.countByUserId(userId),
                "success", messageRepository.countByUserIdAndStatus(userId, MessageStatus.SUCCESS),
                "fail", messageRepository.countByUserIdAndStatus(userId, MessageStatus.FAIL),
                "queued", messageRepository.countByUserIdAndStatus(userId, MessageStatus.QUEUED)
        );
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list() {
        return messageRepository.findAll().stream()
                .sorted(Comparator.comparing(MessageEntity::getCreatedAt))
                .map(this::toMap)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getMessage(Long messageId) {
        MessageEntity m = messageRepository.findById(messageId)
                .orElseThrow(() -> new ApiException(
                        ErrorCode.NOT_FOUND, "message not found: " + messageId
                ));
        return toMap(m);
    }

    // =========================
    // 취소
    // =========================
    @Transactional
    public Map<String, Object> cancel(Long messageId) {
        MessageEntity m = messageRepository.findById(messageId)
                .orElseThrow(() -> new ApiException(
                        ErrorCode.NOT_FOUND, "message not found: " + messageId
                ));

        if (m.getStatus() == MessageStatus.SUCCESS || m.getStatus() == MessageStatus.FAIL) {
            throw new ApiException(
                    ErrorCode.CONFLICT, "already finished: " + m.getStatus()
            );
        }

        m.setStatus(MessageStatus.CANCELLED);
        return Map.of("messageId", m.getId(), "status", m.getStatus().name());
    }

    // =========================
    // Attempt 이력
    // =========================
    @Transactional(readOnly = true)
    public List<Map<String, Object>> history() {
        return attemptRepository.findAllByOrderByCreatedAtAsc().stream()
                .map(a -> Map.<String, Object>of(
                        "attemptId", a.getId(),
                        "messageId", a.getMessage().getId(),
                        "attemptNo", a.getAttemptNo(),
                        "status", a.getStatus(),
                        "provider", a.getProvider(),
                        "httpStatus", a.getHttpStatus(),
                        "createdAt", a.getCreatedAt().toString()
                ))
                .toList();
    }

    // =========================
    // 실패 / 예약
    // =========================
    @Transactional(readOnly = true)
    public List<Map<String, Object>> failures() {
        return messageRepository.findAll().stream()
                .filter(m -> m.getStatus() == MessageStatus.FAIL)
                .map(this::toMap)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> scheduledList() {
        return messageRepository
                .findByStatusOrderByCreatedAtAsc(MessageStatus.SCHEDULED)
                .stream()
                .map(this::toMap)
                .toList();
    }

    // =========================
    // 대체 발송
    // =========================
    @Transactional
    public Map<String, Object> resend(ResendRequest req) {
        MessageEntity origin = messageRepository.findById(req.messageId())
                .orElseThrow(() -> new ApiException(
                        ErrorCode.NOT_FOUND, "message not found: " + req.messageId()
                ));

        if (origin.getChannel() != Channel.EMAIL)
            throw new ApiException(ErrorCode.BAD_REQUEST, "origin is not EMAIL");
        if (origin.getStatus() != MessageStatus.FAIL)
            throw new ApiException(ErrorCode.CONFLICT, "origin status is not FAIL");

        MessageEntity sms = newMessage(
                origin.getUserId(),
                Channel.SMS,
                req.fallbackPhone(),
                origin.getTemplateId(),
                origin.getVariables(),
                null,
                "[대체발송] " + origin.getContent(),
                null
        );

        sms = messageRepository.save(sms);
        sendWithRetry(sms.getId(), false);

        return Map.of(
                "fallbackMessageId", sms.getId(),
                "status", sms.getStatus().name()
        );
    }

    // =========================
    // 유저별 QUEUED 조회/flush
    // =========================
    @Transactional(readOnly = true)
    public Map<String, Object> queueStatusByUser(Long userId) {
        long queued = messageRepository.countByUserIdAndStatus(userId, MessageStatus.QUEUED);
        return Map.of("userId", userId, "queuedCount", queued);
    }

    @Transactional
    public Map<String, Object> flushQueuedByUser(Long userId) {
        if (timeService.isDndNow(userId)) {
            long left = messageRepository.countByUserIdAndStatus(userId, MessageStatus.QUEUED);
            return Map.of(
                    "userId", userId,
                    "flushed", 0,
                    "queuedLeft", left,
                    "message", "DND is active"
            );
        }

        int moved = 0;
        var queued = messageRepository
                .findByUserIdAndStatusOrderByCreatedAtAsc(userId, MessageStatus.QUEUED);

        for (MessageEntity m : queued) {
            if (m.getUserId() != null && timeService.isDndNow(m.getUserId())) continue;
            sendWithRetry(m.getId(), m.getChannel() == Channel.EMAIL);
            moved++;
        }

        long left = messageRepository.countByUserIdAndStatus(userId, MessageStatus.QUEUED);
        return Map.of("userId", userId, "flushed", moved, "queuedLeft", left);
    }

    // =========================
    // 스케줄러
    // =========================
    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void runScheduledMessages() {
        var due = messageRepository
                .findByStatusAndScheduledAtLessThanEqualOrderByScheduledAtAsc(
                        MessageStatus.SCHEDULED, LocalDateTime.now()
                );

        for (MessageEntity m : due) {
            sendWithRetry(m.getId(), m.getChannel() == Channel.EMAIL);
        }
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void flushQueued() {
        var queued = messageRepository
                .findByStatusOrderByCreatedAtAsc(MessageStatus.QUEUED);

        for (MessageEntity m : queued) {
            Long userId = m.getUserId();
            if (userId != null && timeService.isDndNow(userId)) continue;
            sendWithRetry(m.getId(), m.getChannel() == Channel.EMAIL);
        }
    }

    // =========================
    // 핵심 발송 로직
    // =========================
    @Transactional
    public void sendWithRetry(Long messageId, boolean isEmail) {
        MessageEntity m = messageRepository.findById(messageId).orElse(null);
        if (m == null || m.getStatus() == MessageStatus.CANCELLED) return;

        if (m.getUserId() != null && timeService.isDndNow(m.getUserId())) {
            m.setStatus(MessageStatus.QUEUED);
            return;
        }

        m.setStatus(MessageStatus.SENDING);

        // ✅ DB에서 RetryPolicy 읽기 (없으면 defaultRow() 자동 생성)
        MessageConfigEntity cfg = getOrCreateConfig();

        int maxAttempts = cfg.getMaxAttempts();
        long delay = cfg.getBaseDelayMillis();
        double backoff = cfg.getBackoffMultiplier();
        double emailFailRate = cfg.getEmailFailRate();

        for (int attemptNo = 1; attemptNo <= maxAttempts; attemptNo++) {
            recordAttempt(m, attemptNo, "ATTEMPTING", providerOf(m.getChannel()), 0);
            sleep(1000);

            boolean ok = simulateProvider(isEmail, emailFailRate);
            if (ok) {
                recordAttempt(m, attemptNo, "SUCCESS", providerOf(m.getChannel()), 200);
                m.setStatus(MessageStatus.SUCCESS);
                return;
            }

            recordAttempt(m, attemptNo, "FAIL", providerOf(m.getChannel()), 500);
            if (attemptNo == maxAttempts) {
                m.setStatus(MessageStatus.FAIL);
                return;
            }

            sleep(delay);
            delay = (long) (delay * backoff);
        }
    }

    // =========================
    // 내부 헬퍼
    // =========================
    private MessageConfigEntity getOrCreateConfig() {
        return configRepository.findById(1L)
                .orElseGet(() -> configRepository.save(MessageConfigEntity.defaultRow()));
    }

    private void recordAttempt(MessageEntity m, int attemptNo,
                               String status, String provider, int httpStatus) {
        AttemptEntity a = new AttemptEntity();
        a.setMessage(m);
        a.setAttemptNo(attemptNo);
        a.setStatus(status);
        a.setProvider(provider);
        a.setProviderMessageId("prov-" + UUID.randomUUID());
        a.setHttpStatus(httpStatus);
        attemptRepository.save(a);
    }

    private MessageEntity newMessage(
            Long userId,
            Channel ch,
            String dest,
            Long templateId,
            Map<String, String> vars,
            String subject,
            String content,
            LocalDateTime scheduledAt
    ) {
        MessageEntity m = new MessageEntity();
        m.setUserId(userId);
        m.setChannel(ch);
        m.setDestination(dest);
        m.setTemplateId(templateId);
        m.setVariables(vars == null ? Map.of() : vars);
        m.setSubject(subject);
        m.setContent(content);
        m.setStatus(MessageStatus.REQUESTED);
        m.setScheduledAt(scheduledAt);
        return m;
    }

    private void dedupe(String clientRequestId) {
        if (clientRequestId == null || clientRequestId.isBlank()) return;
        if (dedupeRepository.existsByClientRequestId(clientRequestId)) {
            throw new ApiException(
                    ErrorCode.CONFLICT, "duplicate request: " + clientRequestId
            );
        }
        dedupeRepository.save(new DedupeEntity(clientRequestId, null));
    }

    private boolean simulateProvider(boolean isEmail, double emailFailRate) {
        return !isEmail || Math.random() >= emailFailRate;
    }

    private String providerOf(Channel ch) {
        return switch (ch) {
            case EMAIL -> "mock-smtp";
            case SMS -> "mock-sms-gw";
            case PUSH -> "mock-push";
        };
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    private Map<String, Object> toMap(MessageEntity m) {
        return Map.of(
                "id", m.getId(),
                "userId", m.getUserId(),
                "channel", m.getChannel().name(),
                "destination", m.getDestination(),
                "templateId", m.getTemplateId(),
                "status", m.getStatus().name(),
                "scheduledAt", m.getScheduledAt() == null ? null : m.getScheduledAt().toString(),
                "createdAt", m.getCreatedAt().toString(),
                "updatedAt", m.getUpdatedAt().toString()
        );
    }
}