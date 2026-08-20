package com.example.ssewebflux;

import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/sse")
public class SseController {

  private static final Logger log = LoggerFactory.getLogger(SseController.class);

  private static final int MAX_COUNT = 10;

  @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public Flux<ServerSentEvent<String>> stream(
      @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId) {

    int start = parseResumeFrom(lastEventId);
    log.info("WebFlux SSE connected, Last-Event-ID={}, resumeFrom={}", lastEventId, start);

    ServerSentEvent<String> ready = ServerSentEvent.<String>builder()
        .event("ready")
        .id("ready-0")
        .data("webflux-sse-ready@" + Instant.now())
        .build();

    Flux<ServerSentEvent<String>> ticks = Flux.interval(Duration.ofSeconds(1))
        .map(i -> start + i.intValue())
        .takeWhile(n -> n <= MAX_COUNT)
        .concatMap(n -> {
          Flux<ServerSentEvent<String>> batch = Flux.just(
              ServerSentEvent.<String>builder()
                  .event("count")
                  .id(String.valueOf(n))
                  .data("{\"n\":" + n + ",\"ts\":\"" + Instant.now() + "\"}")
                  .build());

          if (n > 0 && n % 3 == 0) {
            ServerSentEvent<String> hb = ServerSentEvent.<String>builder()
                .event("heartbeat")
                .id("hb-" + n)
                .data("ping@" + Instant.now())
                .build();
            batch = Flux.just(hb).concatWith(batch);
          }
          return batch;
        });

    ServerSentEvent<String> done = ServerSentEvent.<String>builder()
        .event("done")
        .id("done-final")
        .data("stream-finished")
        .build();

    return Flux.concat(Mono.just(ready), ticks, Mono.just(done))
        .doOnCancel(() -> log.info("WebFlux SSE cancelled by client"))
        .doOnComplete(() -> log.info("WebFlux SSE completed"))
        .doOnError(ex -> log.warn("WebFlux SSE error: {}", ex.toString()));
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
