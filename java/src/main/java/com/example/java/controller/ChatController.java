package com.example.java.controller;

import com.example.java.dto.ChatDTO;
import com.example.java.service.DeepSeekService;
import jakarta.annotation.PreDestroy;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@RequestMapping("/api/travel")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final DeepSeekService deepSeekService;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public ChatController(DeepSeekService deepSeekService) {
        this.deepSeekService = deepSeekService;
    }

    /**
     * 流式对话：逐段推送 {"content":"..."}，结束时推送 event: done
     */
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@Valid @RequestBody ChatDTO dto) {
        SseEmitter emitter = new SseEmitter(0L);

        executor.execute(() -> {
            try {
                // 立即推送首帧，让浏览器马上拿到响应头，不必等模型首字
                send(emitter, SseEmitter.event().name("start").data("start", MediaType.TEXT_PLAIN));

                deepSeekService.chatStream(
                        dto.getContent(),
                        // 正文
                        delta -> send(emitter, SseEmitter.event()
                                .data(Map.of("content", delta), MediaType.APPLICATION_JSON)),
                        // 思考过程
                        delta -> send(emitter, SseEmitter.event()
                                .name("reasoning")
                                .data(Map.of("content", delta), MediaType.APPLICATION_JSON)));

                send(emitter, SseEmitter.event().name("done").data("[DONE]", MediaType.TEXT_PLAIN));
            } catch (UncheckedIOException e) {
                // 客户端主动断开，无需再写
                log.debug("客户端已断开，停止推送");
            } catch (Exception e) {
                log.error("对话流式生成失败", e);
                send(emitter, SseEmitter.event()
                        .name("error")
                        .data(e.getMessage() == null ? "生成失败" : e.getMessage(), MediaType.TEXT_PLAIN));
            } finally {
                emitter.complete();
            }
        });

        return emitter;
    }

    private void send(SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            emitter.send(event);
        } catch (IllegalStateException e) {
            // emitter 已完成（客户端断开或流程结束），忽略后续写入
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @PreDestroy
    void shutdown() {
        executor.shutdown();
    }
}
