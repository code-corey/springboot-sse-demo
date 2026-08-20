import { useCallback, useEffect, useRef, useState } from 'react'
import type { BackendKind, SseLogItem } from './types'
import { BACKENDS } from './types'

type Props = {
  kind: BackendKind
}

let seq = 0
function nextKey() {
  seq += 1
  return String(seq)
}

export function SsePanel({ kind }: Props) {
  const meta = BACKENDS[kind]
  const [connected, setConnected] = useState(false)
  const [logs, setLogs] = useState<SseLogItem[]>([])
  const esRef = useRef<EventSource | null>(null)
  const listRef = useRef<HTMLUListElement | null>(null)

  const append = useCallback((item: Omit<SseLogItem, 'id' | 'at'>) => {
    setLogs((prev) => [
      ...prev,
      {
        ...item,
        id: nextKey(),
        at: new Date().toLocaleTimeString(),
      },
    ])
  }, [])

  const disconnect = useCallback(() => {
    if (esRef.current) {
      esRef.current.close()
      esRef.current = null
    }
    setConnected(false)
  }, [])

  const connect = useCallback(() => {
    disconnect()
    setLogs([])

    const es = new EventSource(meta.url)
    esRef.current = es
    setConnected(true)
    append({ kind: 'info', message: `Connecting → ${meta.url}` })

    es.onopen = () => {
      append({ kind: 'open', message: 'connection opened' })
    }

    es.onerror = () => {
      // EventSource 在服务端 complete 后也会触发 error；readyState=CLOSED 表示结束
      const state =
        es.readyState === EventSource.CONNECTING
          ? 'CONNECTING (auto-reconnect?)'
          : es.readyState === EventSource.OPEN
            ? 'OPEN'
            : 'CLOSED'
      append({
        kind: 'error',
        message: `onerror · readyState=${state}`,
      })
      if (es.readyState === EventSource.CLOSED) {
        setConnected(false)
        esRef.current = null
      }
    }

    const onNamed = (eventName: string) => (ev: MessageEvent) => {
      append({
        kind: 'event',
        eventName,
        eventId: ev.lastEventId || undefined,
        data: String(ev.data),
      })
    }

    es.addEventListener('ready', onNamed('ready'))
    es.addEventListener('count', onNamed('count'))
    es.addEventListener('heartbeat', onNamed('heartbeat'))
    es.addEventListener('done', onNamed('done'))

    // 无名 event 时走 onmessage；本演示都带 name，这里兜底
    es.onmessage = onNamed('(message)')
  }, [append, disconnect, meta.url])

  useEffect(() => () => disconnect(), [disconnect])

  useEffect(() => {
    const el = listRef.current
    if (el) {
      el.scrollTop = el.scrollHeight
    }
  }, [logs])

  return (
    <section className="panel">
      <header className="panel-header">
        <div>
          <h2>{meta.label}</h2>
          <p className="muted">
            GET <code>{meta.url}</code>
          </p>
        </div>
        <div className="actions">
          <button type="button" onClick={connect} disabled={connected}>
            连接
          </button>
          <button type="button" className="secondary" onClick={disconnect} disabled={!connected}>
            断开
          </button>
          <button
            type="button"
            className="secondary"
            onClick={() => setLogs([])}
            disabled={logs.length === 0}
          >
            清空
          </button>
        </div>
      </header>

      <div className="status">
        <span className={connected ? 'dot on' : 'dot'} />
        {connected ? '已连接' : '未连接'}
        <span className="muted"> · 端口 {meta.port}</span>
      </div>

      <ul className="log" ref={listRef}>
        {logs.length === 0 && (
          <li className="muted empty">点击「连接」后，事件会实时出现在这里</li>
        )}
        {logs.map((item) => (
          <li key={item.id} className={`log-item ${item.kind}`}>
            <time>{item.at}</time>
            {item.kind === 'event' ? (
              <span>
                <strong>{item.eventName}</strong>
                {item.eventId ? <code className="id">id={item.eventId}</code> : null}
                <span className="data">{item.data}</span>
              </span>
            ) : (
              <span>{item.message}</span>
            )}
          </li>
        ))}
      </ul>
    </section>
  )
}
