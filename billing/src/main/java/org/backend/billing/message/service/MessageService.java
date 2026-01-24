package org.backend.billing.message.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;

import org.backend.billing.common.exception.ApiException;
import org.backend.billing.common.exception.ErrorCode;
import org.backend.billing.message.dto.request.SendEmailRequest;
import org.backend.billing.message.dto.request.SendPhoneRequest;
import org.backend.domain.message.entity.Message;
import org.backend.domain.message.entity.MessageAttempt;
import org.backend.domain.message.repository.MessageAttemptRepository;
import org.backend.domain.message.repository.MessageRepository;
import org.backend.domain.message.type.ChannelType;
import org.backend.domain.message.type.MessageStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final MessageAttemptRepository attemptRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Kafka 대신 간단 Queue
    private final BlockingQueue<Long> queue = new LinkedBlockingQueue<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    public MessageService(MessageRepository messageRepository,
                          MessageAttemptRepository attemptRepository) {
        this.messageRepository = messageRepository;
        this.attemptRepository = attemptRepository;
    }

    @PostConstruct
    void startWorker() {
        worker.submit(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Long messageId = queue.take();
                    process(messageId);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (Exception e) {
                    // worker가 죽지 않게 예외만 삼킴 (원하면 로깅 추가)
                }
            }
        });
    }

    // =========================
    // 요구사항 1) Mock 발송 생성
    // =========================
    @Transactional
    public Map<String, Object> sendEmailMock(SendEmailRequest req) {
        String dedupKey = dedupKeyOrThrow(req.clientRequestId());

        Message m = Message.builder()
                .invoice(null)
                .template(null)
                .channelType(ChannelType.EMAIL)
                .status(MessageStatus.PENDING)
                .dedupKey(dedupKey)
                .correlationId(UUID.randomUUID().toString())
                .destination(req.email())
                .retryCount(0)
                .maxRetry(1)
                .availableAt(LocalDateTime.now())
                .build();

        messageRepository.save(m);

        // payload는 attempt에 남김
        String payload = toJson(Map.of(
                "to", req.email(),
                "subject", Optional.ofNullable(req.subject()).orElse(""),
                "content", Optional.ofNullable(req.content()).orElse("")
        ));

        MessageAttempt a = MessageAttempt.attempting(m, 1L, providerOf(ChannelType.EMAIL), payload);
        attemptRepository.save(a);

        queue.offer(m.getId());

        // ✅ 여긴 null 안 들어가서 Map.of 써도 안전하지만, 통일감 위해 LinkedHashMap 사용
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("messageId", m.getId());
        res.put("status", m.getStatus().name());
        return res;
    }

    @Transactional
    public Map<String, Object> sendSmsMock(SendPhoneRequest req) {
        String dedupKey = dedupKeyOrThrow(req.clientRequestId());

        Message m = Message.builder()
                .invoice(null)
                .template(null)
                .channelType(ChannelType.SMS)
                .status(MessageStatus.PENDING)
                .dedupKey(dedupKey)
                .correlationId(UUID.randomUUID().toString())
                .destination(req.phone())
                .retryCount(0)
                .maxRetry(1)
                .availableAt(LocalDateTime.now())
                .build();

        messageRepository.save(m);

        String payload = toJson(Map.of(
                "to", req.phone(),
                "content", Optional.ofNullable(req.content()).orElse("")
        ));

        MessageAttempt a = MessageAttempt.attempting(m, 1L, providerOf(ChannelType.SMS), payload);
        attemptRepository.save(a);

        queue.offer(m.getId());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("messageId", m.getId());
        res.put("status", m.getStatus().name());
        return res;
    }

    // =========================
    // 프론트(목록)
    // =========================
    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(String status, String channel, String q) {
        List<Message> base;

        if (notBlank(status) && notBlank(channel)) {
            base = messageRepository.findTop200ByStatusAndChannelTypeOrderByCreatedAtDesc(
                    parseStatus(status), parseChannel(channel)
            );
        } else if (notBlank(status)) {
            base = messageRepository.findTop200ByStatusOrderByCreatedAtDesc(parseStatus(status));
        } else if (notBlank(channel)) {
            base = messageRepository.findTop200ByChannelTypeOrderByCreatedAtDesc(parseChannel(channel));
        } else {
            base = messageRepository.findTop200ByOrderByCreatedAtDesc();
        }

        if (notBlank(q)) {
            base = base.stream()
                    .filter(m ->
                            String.valueOf(m.getId()).contains(q)
                                    || (m.getDestination() != null && m.getDestination().contains(q))
                    )
                    .toList();
        }

        return base.stream().map(this::toListRow).toList();
    }

    // =========================
    // 프론트(상세)
    // =========================
    @Transactional(readOnly = true)
    public Map<String, Object> getMessage(Long messageId) {
        Message m = messageRepository.findById(messageId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "message not found: " + messageId));

        List<MessageAttempt> attempts = attemptRepository.findTop200ByMessage_IdOrderByAttemptNoAsc(messageId);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", m.getId());
        out.put("status", uiStatus(m.getStatus()));
        out.put("channel", m.getChannelType().name());
        out.put("provider", providerOf(m.getChannelType()));
        out.put("to", m.getDestination());
        out.put("templateId", (m.getTemplate() == null) ? null : m.getTemplate().getId());
        out.put("createdAt", (m.getCreatedAt() == null) ? null : m.getCreatedAt().toString());

        // payload는 마지막 attempt의 requestPayload로
        String payload = attempts.isEmpty() ? null : attempts.get(attempts.size() - 1).getRequestPayload();
        out.put("payload", payload);

        // ✅ Map.of 쓰면 null 들어올 때 NPE -> LinkedHashMap으로 교체
        List<Map<String, Object>> attemptRows = new ArrayList<>();
        for (MessageAttempt a : attempts) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("no", a.getAttemptNo());
            r.put("status", a.getStatus().name());
            r.put("http", a.getHttpStatus());
            r.put("providerMsgId", a.getProviderMessageId()); // null 가능
            r.put("at", (a.getCreatedAt() == null) ? null : a.getCreatedAt().toString());
            attemptRows.add(r);
        }
        out.put("attempts", attemptRows);

        return out;
    }

    // =========================
    // Worker 처리
    // =========================
    @Transactional
    protected void process(Long messageId) {
        Message m = messageRepository.findById(messageId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "message not found: " + messageId));

        m.markSending();

        if (m.getChannelType() == ChannelType.EMAIL) {
            sleep(1000);
            boolean ok = Math.random() >= 0.01; // 1% 실패
            complete(m, ok);
            return;
        }

        // SMS는 성공 처리
        complete(m, true);
    }

    private void complete(Message m, boolean ok) {
        List<MessageAttempt> attempts = attemptRepository.findTop200ByMessage_IdOrderByAttemptNoAsc(m.getId());
        MessageAttempt last = attempts.isEmpty() ? null : attempts.get(attempts.size() - 1);

        if (ok) {
            if (last != null) last.success("prov-" + UUID.randomUUID(), 200);
            m.markSent();
        } else {
            if (last != null) last.fail("PROVIDER_ERROR", "Mock provider failed", 500);
            m.markFail();
        }
    }

    // =========================
    // Helpers
    // =========================
    private boolean notBlank(String s) { return s != null && !s.isBlank(); }

    private String dedupKeyOrThrow(String clientRequestId) {
        if (clientRequestId == null || clientRequestId.isBlank()) {
            throw new ApiException(ErrorCode.BAD_REQUEST, "clientRequestId is required");
        }
        if (messageRepository.findByDedupKey(clientRequestId).isPresent()) {
            throw new ApiException(ErrorCode.CONFLICT, "duplicate request: " + clientRequestId);
        }
        return clientRequestId;
    }

    private String toJson(Object o) {
        try { return objectMapper.writeValueAsString(o); }
        catch (Exception e) { return "{}"; }
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); }
        catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
    }

    private String providerOf(ChannelType ch) {
        return switch (ch) {
            case EMAIL -> "mock-smtp";
            case SMS -> "mock-sms-gw";
            case PUSH -> "mock-push";
        };
    }

    private String uiStatus(MessageStatus s) {
        return switch (s) {
            case SENT -> "SUCCESS";
            case FAILED -> "FAIL";
            default -> "RETRY";
        };
    }

    private MessageStatus parseStatus(String s) {
        String u = s.toUpperCase();
        return switch (u) {
            case "SUCCESS", "SENT" -> MessageStatus.SENT;
            case "FAIL", "FAILED" -> MessageStatus.FAILED;
            default -> MessageStatus.PENDING;
        };
    }

    private ChannelType parseChannel(String s) {
        return ChannelType.valueOf(s.toUpperCase());
    }

    // ✅ 여기가 500의 핵심 원인(기존 Map.of에 null 들어감) -> LinkedHashMap으로 수정
    private Map<String, Object> toListRow(Message m) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", m.getId());
        row.put("status", uiStatus(m.getStatus()));
        row.put("channel", m.getChannelType().name());
        row.put("provider", providerOf(m.getChannelType()));
        row.put("to", m.getDestination());
        row.put("templateId", (m.getTemplate() == null) ? null : m.getTemplate().getId());
        row.put("createdAt", (m.getCreatedAt() == null) ? null : m.getCreatedAt().toString());
        return row;
    }
}