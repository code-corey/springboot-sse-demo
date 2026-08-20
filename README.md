# springboot-sse-demo

Spring Boot **4.1.0** SSE 演示仓库：一个 React 前端 + 两套后端（MVC `SseEmitter` / WebFlux `Flux`）。

配套博客（本站）：

- [SSE 原理与 SseEmitter](https://langkemaoxin.github.io/Java/springboot/boot-sse-01-principle-and-sseemitter.html)
- [WebFlux 与 Flux 流式推送](https://langkemaoxin.github.io/Java/springboot/boot-sse-02-webflux.html)
（若站点尚未重新部署，链接可能暂时 404，以仓库与本地博客源文件为准。）

## 结构

```text
springboot-sse-demo/
├── frontend/           # Vite + React + TypeScript（EventSource）
├── backend-mvc/        # Spring Boot WebMVC + SseEmitter   → :8081
└── backend-webflux/    # Spring Boot WebFlux + ServerSentEvent → :8082
```

| 服务 | 技术 | 端口 | 端点 |
|------|------|------|------|
| `backend-mvc` | `spring-boot-starter-webmvc` + `SseEmitter` | 8081 | `GET /api/sse/stream` |
| `backend-webflux` | `spring-boot-starter-webflux` + `ServerSentEvent` | 8082 | `GET /api/sse/stream` |
| `frontend` | React + `EventSource` | 5173 | 浏览器演示台 |

## 环境要求

- JDK 17+（本机可用 17–25）
- Maven 3.9+
- Node.js 20+（前端）

## 快速演示

开 **三个终端**：

### 1）启动 MVC 后端

```bash
cd backend-mvc
mvn spring-boot:run
```

看到端口 `8081` 起来即可。

### 2）启动 WebFlux 后端

```bash
cd backend-webflux
mvn spring-boot:run
```

端口 `8082`。

### 3）启动前端

```bash
cd frontend
npm install
npm run dev
```

浏览器打开 Vite 提示的地址（一般是 `http://localhost:5173`）。

### 4）页面上怎么点

1. Tab 切到 **MVC · SseEmitter** 或 **WebFlux · Flux**
2. 点 **连接**
3. 事件流大致顺序：`ready` → 若干 `count`（约每秒）→ 每隔约 3 条出现 `heartbeat` → 最后 `done`
4. 流结束后 `EventSource` 会进入 `CLOSED`，日志里会出现 `onerror · readyState=CLOSED`（这是正常结束表现，不是业务故障）
5. 可在 Chrome DevTools → **Network** → 选中 `stream` → 确认 `Content-Type: text/event-stream`，Response 持续追加事件帧

### 可选：用 curl 看裸协议

```bash
curl -N -H "Accept: text/event-stream" http://localhost:8081/api/sse/stream
curl -N -H "Accept: text/event-stream" http://localhost:8082/api/sse/stream
```

## 事件约定（两端一致）

| event | 含义 |
|-------|------|
| `ready` | 连接建立后的首条命名事件 |
| `count` | 计数业务事件，`id` 为数字，便于 `Last-Event-ID` 续传演示 |
| `heartbeat` | 心跳注释性事件 |
| `done` | 服务端主动结束前的收尾事件 |

两端都读取请求头 `Last-Event-ID`：若为纯数字，则从 `id+1` 继续推 `count`（浏览器自动重连时会带上）。

## License

MIT
