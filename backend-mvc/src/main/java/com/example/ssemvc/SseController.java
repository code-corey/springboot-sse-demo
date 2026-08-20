package com.example.ssemvc;

import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/sse")
public class SseController {

  private static final Logger log = LoggerFactory.getLogger(SseController.class);

  /** 演示：推送约 10 条计数后结束；期间穿插 heartbeat */
  private static final int MAX_COUNT = 10;

  /** 30 秒超时；演示流通常在结束前就会 complete */
  private static final long TIMEOUT_MS = 30_000L;

  private final ScheduledExecutorService scheduler =
      Executors.newScheduledThreadPool(4, r -> {
        Thread t = new Thread(r, "sse-mvc-worker");
        t.setDaemon(true);
        return t;
      });

  @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter stream(
      @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId) {

    SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
    AtomicInteger next = new AtomicInteger(parseResumeFrom(lastEventId));

    log.info("MVC SSE connected, Last-Event-ID={}, resumeFrom={}", lastEventId, next.get());

    emitter.onCompletion(() -> log.info("MVC SSE completed"));
    emitter.onTimeout(() -> {
      log.warn("MVC SSE timeout");
      emitter.complete();
    });
    emitter.onError(ex -> log.warn("MVC SSE error: {}", ex.toString()));

    try {
      emitter.send(SseEmitter.event()
          .name("ready")
          .id("ready-0")
          .data("mvc-sse-ready@" + Instant.now()));
    }
    catch (IOException e) {
      emitter.completeWithError(e);
      return emitter;
    }

    scheduleNext(emitter, next);
    return emitter;
  }

  private void scheduleNext(SseEmitter emitter, AtomicInteger next) {
    scheduler.schedule(() -> {
      int n = next.getAndIncrement();
      try {
        if (n > MAX_COUNT) {
          emitter.send(SseEmitter.event()
              .name("done")
              .id("done-" + n)
              .data("stream-finished"));
          emitter.complete();
          return;
        }

        if (n > 0 && n % 3 == 0) {
          emitter.send(SseEmitter.event()
              .name("heartbeat")
              .id("hb-" + n)
              .data("ping@" + Instant.now()));
        }

        emitter.send(SseEmitter.event()
            .name("count")
            .id(String.valueOf(n))
            .data("{\"n\":" + n + ",\"ts\":\"" + Instant.now() + "\"}"));

        scheduleNext(emitter, next);
      }
      catch (IOException | IllegalStateException ex) {
        log.debug("client gone: {}", ex.toString());
        emitter.completeWithError(ex);
      }
    }, 1, TimeUnit.SECONDS);
  }

  private static int parseResumeFrom(String lastEventId) {
    if (lastEventId == null || lastEventId.isBlank()) {
      return 1;
    }
    try {
      return Integer.parseInt(lastEventId.trim()) + 1;
    }
    catch (NumberFormatException ignored) {
      return 1;
    }
  }
}
