package com.fyq.shallowcloudlibrarybackend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Service
public class MessageUnreadSseService {

    private static final long SSE_TIMEOUT_MILLIS = 30 * 60 * 1000L;

    private final Map<Long, CopyOnWriteArrayList<SseEmitter>> userEmitterMap = new ConcurrentHashMap<>();

    public SseEmitter connect(Long userId, long unreadCount) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MILLIS);
        userEmitterMap.computeIfAbsent(userId, key -> new CopyOnWriteArrayList<>()).add(emitter);

        emitter.onCompletion(() -> removeEmitter(userId, emitter));
        emitter.onTimeout(() -> {
            removeEmitter(userId, emitter);
            emitter.complete();
        });
        emitter.onError(error -> removeEmitter(userId, emitter));

        sendUnreadCount(userId, emitter, unreadCount);
        return emitter;
    }

    public void pushUnreadCount(Long userId, long unreadCount) {
        List<SseEmitter> emitters = userEmitterMap.get(userId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : emitters) {
            sendUnreadCount(userId, emitter, unreadCount);
        }
    }

    private void sendUnreadCount(Long userId, SseEmitter emitter, long unreadCount) {
        try {
            emitter.send(SseEmitter.event().name("count").data(unreadCount));
        } catch (IOException e) {
            removeEmitter(userId, emitter);
            emitter.completeWithError(e);
            log.debug("push unread count failed, userId={}, error={}", userId, e.getMessage());
        }
    }

    private void removeEmitter(Long userId, SseEmitter emitter) {
        List<SseEmitter> emitters = userEmitterMap.get(userId);
        if (emitters == null) {
            return;
        }
        emitters.remove(emitter);
        if (emitters.isEmpty()) {
            userEmitterMap.remove(userId);
        }
    }
}
