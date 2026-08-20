export type SseLogItem = {
  id: string
  at: string
  kind: 'event' | 'open' | 'error' | 'info'
  eventName?: string
  eventId?: string
  data?: string
  message?: string
}

export type BackendKind = 'mvc' | 'webflux'

export const BACKENDS: Record<
  BackendKind,
  { label: string; url: string; port: number }
> = {
  mvc: {
    label: 'Spring MVC · SseEmitter',
    url: 'http://localhost:8081/api/sse/stream',
    port: 8081,
  },
  webflux: {
    label: 'Spring WebFlux · Flux',
    url: 'http://localhost:8082/api/sse/stream',
    port: 8082,
  },
}
