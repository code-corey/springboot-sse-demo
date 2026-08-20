import { useState } from 'react'
import { SsePanel } from './SsePanel'
import type { BackendKind } from './types'
import './App.css'

function App() {
  const [tab, setTab] = useState<BackendKind>('mvc')

  return (
    <div className="app">
      <header className="hero">
        <p className="eyebrow">springboot-sse-demo</p>
        <h1>Spring Boot SSE 演示台</h1>
        <p className="lead">
          左侧 / Tab 切换两套后端：MVC <code>SseEmitter</code>（:8081）与 WebFlux{' '}
          <code>Flux&lt;ServerSentEvent&gt;</code>（:8082）。前端用浏览器原生{' '}
          <code>EventSource</code> 订阅。
        </p>
      </header>

      <nav className="tabs" aria-label="后端切换">
        <button
          type="button"
          className={tab === 'mvc' ? 'tab active' : 'tab'}
          onClick={() => setTab('mvc')}
        >
          MVC · SseEmitter
        </button>
        <button
          type="button"
          className={tab === 'webflux' ? 'tab active' : 'tab'}
          onClick={() => setTab('webflux')}
        >
          WebFlux · Flux
        </button>
      </nav>

      <SsePanel key={tab} kind={tab} />

      <footer className="tips">
        <h3>演示步骤（简版）</h3>
        <ol>
          <li>
            终端 1：<code>cd backend-mvc && mvn spring-boot:run</code>
          </li>
          <li>
            终端 2：<code>cd backend-webflux && mvn spring-boot:run</code>
          </li>
          <li>
            终端 3：<code>cd frontend && npm run dev</code>，打开提示的本地地址
          </li>
          <li>
            点「连接」，观察 <code>ready → count / heartbeat → done</code>；DevTools → Network
            里看 <code>text/event-stream</code>
          </li>
        </ol>
      </footer>
    </div>
  )
}

export default App
