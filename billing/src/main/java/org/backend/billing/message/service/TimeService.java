package org.backend.billing.message.service;

import java.time.LocalTime;
import java.util.Map;

import org.backend.billing.message.dto.request.TimeUpdateRequest;
import org.backend.billing.message.entity.UserDndConfigEntity;
import org.backend.billing.message.repository.UserDndConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TimeService {

    private final UserDndConfigRepository dndRepository;

    public TimeService(UserDndConfigRepository dndRepository) {
        this.dndRepository = dndRepository;
    }

    // ✅ 읽기 전용: 없으면 "생성하지 않고" default를 메모리로만 만들어 반환
    private UserDndConfigEntity getOrDefault(Long userId) {
        return dndRepository.findByUserId(userId)
                .orElseGet(() -> UserDndConfigEntity.defaultFor(userId));
    }

    // ✅ 쓰기용: 없으면 DB에 생성
    private UserDndConfigEntity getOrCreate(Long userId) {
        return dndRepository.findByUserId(userId)
                .orElseGet(() -> dndRepository.save(UserDndConfigEntity.defaultFor(userId)));
    }

    // 조회
    @Transactional(readOnly = true)
    public Map<String, Object> get(Long userId) {
        var c = getOrDefault(userId);
        return Map.of(
                "userId", userId,
                "enabled", c.isEnabled(),
                "startTime", c.getStartTime().toString(),
                "endTime", c.getEndTime().toString(),
                "updatedAt", c.getUpdatedAt().toString(),
                "dndNow", isDndNow(userId)
        );
    }

    // 업데이트 (없으면 생성 후 업데이트)
    @Transactional
    public Map<String, Object> update(Long userId, TimeUpdateRequest req) {
        var c = getOrCreate(userId);

        if (req.enabled() != null) c.setEnabled(req.enabled());
        c.setStartTime(LocalTime.parse(req.startTime()));
        c.setEndTime(LocalTime.parse(req.endTime()));

        // dirty checking 업데이트
        return get(userId);
    }

    @Transactional
    public Map<String, Object> enable(Long userId) {
        var c = getOrCreate(userId);
        c.setEnabled(true);
        return get(userId);
    }

    @Transactional
    public Map<String, Object> disable(Long userId) {
        var c = getOrCreate(userId);
        c.setEnabled(false);
        return get(userId);
    }

    @Transactional(readOnly = true)
    public boolean isDndNow(Long userId) {
        var c = getOrDefault(userId);
        if (!c.isEnabled()) return false;

        LocalTime now = LocalTime.now();
        LocalTime start = c.getStartTime();
        LocalTime end = c.getEndTime();

        // 22:00~08:00 같이 자정 걸치는 케이스 처리
        if (start.isBefore(end)) {
            return !now.isBefore(start) && now.isBefore(end);
        } else {
            return !now.isBefore(start) || now.isBefore(end);
        }
    }
}