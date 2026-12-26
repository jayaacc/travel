# Travel 智能旅游助手

一个基于 **Vue 3 + Vant + Spring Boot + DeepSeek** 的前后端分离旅游助手项目，提供两种核心能力：

1. **智能行程规划**：输入目的地、预算和旅行天数，由大模型生成每日行程、景点介绍、交通建议、预算明细和旅行提示。
2. **AI 流式对话**：以“资深旅行博主”的角色回答旅行问题，支持思考过程展示、正文逐字输出、Markdown 渲染和停止生成。

项目面向移动端 H5 场景，前端负责交互与展示，后端负责参数校验、统一响应、异常处理以及大模型调用。

---

## 1. 功能概览

### 1.1 首页：创建旅行规划

- 通过 Vant 底部弹窗和城市选择器选择目的地。
- 提供北京、上海、广州、深圳等热门城市快捷选择。
- 填写预算和旅行天数。
- 点击“开始规划”前进行前端校验，失败时使用 Toast 提示。
- 校验通过后携带 `city`、`budget`、`days` 跳转到行程详情页。

前端当前校验规则：

| 字段 | 规则 |
| --- | --- |
| 目的地 | 必选，且必须位于当前城市列表中 |
| 预算 | 必填、必须是大于 0 的有限数字、不能超过 1,000,000 |
| 天数 | 必填、必须是正整数、不能超过 365 |

### 1.2 行程详情页

详情页具有完整的三种状态：

- **生成中**：展示 Loading 和预计等待提示。
- **生成失败**：展示后端返回的错误原因，并提供“重新生成”按钮。
- **生成成功**：展示完整行程内容。

成功后的页面包括：

- 目的地、旅行天数和总预算摘要。
- 按天折叠的行程安排，默认展开第一天。
- 每天分为上午、下午、晚上三个时段。
- 每个时段展示景点、游览时长、门票、交通方式和介绍。
- 住宿、餐饮、交通、门票、其他等预算明细。
- 大模型生成的旅行温馨提示。
- “咨询 AI 助手”入口，可直接进入对话页面。

### 1.3 AI 对话页

- 默认展示快捷问题，点击即可发起对话。
- 用户消息和 AI 消息使用不同气泡展示。
- 连接建立后立即进入生成状态。
- 模型思考阶段实时展示思考过程摘要。
- 正文以流式方式逐段渲染，而不是等待完整答案后一次性展示。
- 支持 Markdown 标题、列表、加粗、行内代码等格式。
- 自动滚动到最新消息。
- 生成过程中可将“发送”切换为“停止”，主动中断请求。
- 请求失败时展示错误气泡和 Toast。
- 离开页面时自动终止未完成的请求。

### 1.4 我的页面

- 展示游客卡片。
- 提供我的收藏、历史记录、设置、关于我们和版本信息入口。
- 当前这些入口主要用于界面演示，收藏、历史记录和设置尚未接入真实业务数据。

### 1.5 全局导航

- 首页、对话、我的三个主页面展示底部 Tabbar。
- 详情页隐藏 Tabbar，使用顶部导航栏返回。
- Tabbar 高亮状态会跟随路由变化，刷新页面后仍能保持正确选中项。
- 页面使用移动端宽度限制、弹性布局和 iOS 弹性滚动适配。

---

## 2. 技术栈

### 前端

| 技术 | 版本/用途 |
| --- | --- |
| Vue | 3.5，Composition API 与 `<script setup>` |
| Vite | 8.4，开发服务器、构建和接口代理 |
| Vue Router | 4.x，History 模式路由和页面懒加载 |
| Vant | 4.10，移动端 UI 组件库 |
| Marked | Markdown 解析与渲染 |
| Fetch API | 普通接口请求和流式响应读取 |
| AbortController | 中断流式对话请求 |

### 后端

| 技术 | 版本/用途 |
| --- | --- |
| Java | 25 |
| Spring Boot | 4.2.1 |
| Spring Web MVC | REST 接口、参数绑定和 SSE |
| Jakarta Validation | DTO 参数校验 |
| Spring RestClient | 调用 DeepSeek HTTP API |
| Jackson 3 | JSON 序列化、反序列化和模型输出解析 |
| Lombok | 简化 DTO 和通用响应对象代码 |
| Java 虚拟线程 | 执行流式对话任务，避免长期占用平台线程 |
| Maven Wrapper | 统一后端构建方式 |

> 后端使用 Spring Boot 4 对应的 Jackson 3，包名为 `tools.jackson.*`，不是旧版本的 `com.fasterxml.jackson.*`。

### AI 服务

- 默认 Base URL：`https://api.deepseek.com`
- 当前配置模型：`deepseek-flash`
- 行程规划使用普通 JSON 响应，并启用 `response_format: json_object`。
- AI 对话使用上游流式接口，并通过 SSE 转发给前端。

---

## 3. 系统架构

```mermaid
flowchart LR
    U[移动端用户] --> H5[Vue 3 H5 前端]
    H5 -->|开发环境 /api 代理| VITE[Vite Dev Server]
    VITE --> API[Spring Boot 后端]
    H5 -->|生产环境 HTTP 请求| API
    API --> VALIDATE[参数校验与异常处理]
    API --> RESULT[统一响应包装]
    API --> DS[DeepSeekService]
    DS -->|普通 JSON 请求| DEEPSEEK[DeepSeek API]
    DS -->|流式请求| DEEPSEEK
    DEEPSEEK -->|行程 JSON| DS
    DEEPSEEK -->|SSE 增量内容| DS
    DS -->|结构化行程或 SSE 消息| H5
```

### 模块职责

| 模块 | 职责 |
| --- | --- |
| H5 页面层 | 表单录入、页面状态、数据展示、流式渲染和用户交互 |
| Vue Router | 页面切换、详情页 Query 参数传递 |
| Controller | 暴露 HTTP 接口、接收 DTO、触发参数校验 |
| DTO | 定义接口入参及必填规则 |
| DeepSeekService | 构造提示词、调用模型、解析普通或流式响应 |
| GlobalResponseAdvice | 自动包装普通 Controller 返回值 |
| GlobalExceptionHandler | 将参数、JSON、AI 服务和系统异常转为可读响应 |
| Result | 定义普通接口的统一返回结构 |

---

## 4. 项目目录

```text
travel/
├── README.md                         # 项目说明
├── h5/                               # 移动端前端
│   ├── package.json
│   ├── vite.config.js                # Vite 配置与 /api 代理
│   └── src/
│       ├── main.js                   # Vue、Router、Vant 入口
│       ├── App.vue                   # 页面容器、Tabbar 与全局布局
│       ├── style.css                 # 全局样式
│       ├── router/index.js           # 路由配置
│       └── views/
│           ├── home/index.vue        # 首页与规划表单
│           ├── detail/index.vue      # AI 行程详情
│           ├── chat/index.vue        # SSE 流式对话
│           └── profile/index.vue     # 我的页面
└── java/                             # Spring Boot 后端
    ├── pom.xml
    └── src/main/
        ├── resources/application.yml # 服务端口与模型配置
        └── java/com/example/java/
            ├── JavaApplication.java  # 应用入口
            ├── controller/
            │   ├── TravelController.java
            │   └── ChatController.java
            ├── dto/
            │   ├── TravelRecommendDTO.java
            │   └── ChatDTO.java
            ├── service/
            │   └── DeepSeekService.java
            └── common/
                ├── Result.java
                ├── GlobalResponseAdvice.java
                ├── GlobalExceptionHandler.java
                └── AiServiceException.java
```

---

## 5. 本地运行

### 5.1 环境要求

- JDK 25。
- Node.js，建议使用满足 Vite 8 要求的当前 LTS 版本。
- npm。
- 可用的 DeepSeek API Key。
- 不需要单独安装 Maven，可直接使用项目中的 Maven Wrapper。

### 5.2 配置后端

后端配置文件：`java/src/main/resources/application.yml`。

主要配置项：

```yaml
server:
  port: 3200

llm:
  model: deepseek-flash
  api-key: 你的 DeepSeek API Key
  base-url: https://api.deepseek.com
```

| 配置 | 说明 | 代码默认值 |
| --- | --- | --- |
| `server.port` | 后端监听端口 | 当前配置为 3200 |
| `llm.model` | 调用的模型名称 | `deepseek-chat` |
| `llm.api-key` | DeepSeek API Key | 空字符串 |
| `llm.base-url` | DeepSeek API 地址 | `https://api.deepseek.com` |

未配置 API Key 时，行程和对话接口会返回“尚未配置大模型 API Key”。

### 5.3 启动后端

```bash
cd java
./mvnw spring-boot:run
```

启动成功后，后端地址为：

```text
http://localhost:3200
```

可以通过健康示例接口检查服务是否启动：

```bash
curl http://localhost:3200/api/travel/hello
```

### 5.4 启动前端

另开终端：

```bash
cd h5
npm install
npm run dev
```

默认访问地址：

```text
http://localhost:5173
```

前端将 `/api` 请求代理到 `http://localhost:3200`，开发环境不需要额外处理浏览器跨域。

如果后端运行在其他地址或端口，可以临时覆盖代理目标：

```bash
VITE_API_TARGET=http://localhost:3201 npm run dev
```

修改后端 Java 代码后，需要重启后端进程；仅修改前端源码时，Vite 会自动热更新。

---

## 6. 页面与路由

项目使用 Vue Router 的 History 模式，所有页面组件均采用懒加载。

| 路径 | 名称 | 页面 | 说明 |
| --- | --- | --- | --- |
| `/` | `Home` | 首页 | 选择目的地、预算、天数，进入规划流程 |
| `/detail` | `Detail` | 行程详情 | 调用模型接口并展示行程 |
| `/chat` | `Chat` | AI 对话 | 流式旅行问答 |
| `/profile` | `Profile` | 我的 | 用户卡片和功能入口 |

详情页通过 Query 接收参数：

```text
/detail?city=北京&budget=5000&days=3
```

| 参数 | 含义 |
| --- | --- |
| `city` | 目的地 |
| `budget` | 总预算，单位为元 |
| `days` | 旅行天数 |

详情页挂载后会根据这些参数请求 `/api/travel/recommend`。页面标题、摘要和请求参数优先使用模型返回结果，缺失时使用 URL 中的值兜底。

---

## 7. 核心业务流程

### 7.1 行程规划流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant H as 首页
    participant D as 详情页
    participant C as TravelController
    participant S as DeepSeekService
    participant A as DeepSeek

    U->>H: 填写城市、预算、天数
    H->>H: 前端规则校验
    alt 校验失败
        H-->>U: Toast 显示具体原因
    else 校验通过
        H->>D: 跳转 /detail 并携带 Query 参数
        D-->>U: 展示“正在生成旅游规划”
        D->>C: POST /api/travel/recommend
        C->>C: DTO 必填校验
        C->>S: recommend(dto)
        S->>S: 构造提示词和 JSON 输出约束
        S->>A: POST /chat/completions
        A-->>S: 返回 JSON 字符串
        S->>S: 解析为 JsonNode
        S-->>C: 结构化行程
        C-->>D: Result.success(data)
        D->>D: 映射每日行程、预算和提示
        D-->>U: 展示完整行程
    end
```

行程规划不是流式接口。模型生成期间，详情页持续显示加载状态；失败后可直接重试。

### 7.2 流式对话流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant V as 对话页
    participant C as ChatController
    participant S as DeepSeekService
    participant A as DeepSeek

    U->>V: 输入问题或点击快捷问题
    V->>V: 添加用户消息和 AI 思考气泡
    V->>C: POST /api/travel/chat
    C-->>V: event: start
    C->>S: chatStream(...)
    S->>A: stream=true
    loop 上游持续生成
        A-->>S: reasoning_content / content
        S-->>C: 对应回调
        C-->>V: event: reasoning 或正文 data
        V->>V: 增量更新消息并滚动到底部
    end
    C-->>V: event: done
    V-->>U: 完成渲染，恢复发送状态
```

前端使用 `fetch + ReadableStream`，而不是 `EventSource`，因为当前接口是需要 JSON 请求体的 POST 请求，原生 `EventSource` 只支持 GET。

---

## 8. 接口文档

### 8.1 普通接口统一返回格式

除 SSE 流式接口外，普通 Controller 返回值会被统一包装为：

```json
{
  "success": true,
  "code": 200,
  "data": {},
  "msg": "成功"
}
```

失败示例：

```json
{
  "success": false,
  "code": 400,
  "data": null,
  "msg": "目的地不能为空"
}
```

字段说明：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `success` | Boolean | 是否成功 |
| `code` | Number | 业务/HTTP 语义状态码，如 200、400、404、500 |
| `data` | Any | 成功数据，失败时通常为 `null` |
| `msg` | String | 成功或错误提示 |

### 8.2 示例接口

```http
GET /api/travel/hello
```

当前返回：

```json
{
  "success": true,
  "code": 200,
  "data": "hello word",
  "msg": "成功"
}
```

其中 `hello word` 是当前代码中的原始字符串。

### 8.3 生成行程推荐

```http
POST /api/travel/recommend
Content-Type: application/json
```

请求体：

```json
{
  "city": "北京",
  "budget": 5000,
  "days": 3
}
```

后端必填规则：

| 字段 | 类型 | 规则 |
| --- | --- | --- |
| `city` | String | `@NotBlank`，不能只包含空白字符 |
| `budget` | Integer | `@NotNull` |
| `days` | Integer | `@NotNull` |

> 前端还会限制预算范围和天数范围，后端当前只负责必填校验。不能只依赖前端校验，后续可在 DTO 上补充正数、整数范围等约束。

成功响应中的 `data` 结构：

```json
{
  "success": true,
  "code": 200,
  "msg": "成功",
  "data": {
    "success": true,
    "city": "北京",
    "days": 3,
    "totalBudget": 5000,
    "dailyItinerary": [
      {
        "day": 1,
        "date": "第1天",
        "morning": {
          "spot": "景点名称",
          "duration": "游览时长",
          "ticket": "门票说明",
          "transportation": "交通建议",
          "description": "景点介绍"
        },
        "afternoon": {
          "spot": "景点名称",
          "duration": "游览时长",
          "ticket": "门票说明",
          "transportation": "交通建议",
          "description": "景点介绍"
        },
        "evening": {
          "spot": "景点名称",
          "duration": "游览时长",
          "ticket": "门票说明",
          "transportation": "交通建议",
          "description": "景点介绍"
        }
      }
    ],
    "budgetBreakdown": {
      "accommodation": "住宿费用说明",
      "food": "餐饮费用说明",
      "transportation": "交通费用说明",
      "tickets": "门票费用说明",
      "other": "其他费用说明"
    },
    "tips": [
      "注意事项1",
      "注意事项2"
    ]
  }
}
```

说明：

- 外层 `success/code/msg` 是后端统一响应。
- `data` 是大模型按照提示词生成的行程 JSON。
- 预算明细允许是带解释的文字，不仅是数值。
- 前端会过滤没有景点名称的时段，因此模型缺少某个时段时不会展示空白卡片。

调用示例：

```bash
curl -X POST http://localhost:3200/api/travel/recommend \
  -H 'Content-Type: application/json' \
  -d '{"city":"北京","budget":5000,"days":3}'
```

### 8.4 流式 AI 对话

```http
POST /api/travel/chat
Content-Type: application/json
Accept: text/event-stream
```

请求体：

```json
{
  "content": "北京有哪些必去的景点？"
}
```

| 字段 | 类型 | 规则 |
| --- | --- | --- |
| `content` | String | `@NotBlank`，不能为空或只包含空白字符 |

正常响应类型：

```text
Content-Type: text/event-stream
```

事件协议：

| 事件 | Data | 含义 |
| --- | --- | --- |
| `start` | `start` | 连接建立，立即刷新响应头 |
| `reasoning` | `{"content":"..."}` | 模型思考过程增量 |
| 默认 `message` | `{"content":"..."}` | 正式回答正文增量 |
| `done` | `[DONE]` | 本次生成结束 |
| `error` | 错误文本 | 流式生成过程中发生错误 |

报文示例：

```text
event:start
data:start

event:reasoning
data:{"content":"正在分析用户的旅行需求"}

data:{"content":"北京的热门景点包括"}

data:{"content":"故宫、天安门广场等。"}

event:done
data:[DONE]
```

注意：

- 正文事件没有显式 `event` 字段时，按 SSE 规范属于默认 `message` 事件。
- 请求参数校验失败发生在流式响应建立之前，此时返回普通统一 JSON，而不是 SSE。
- 流式响应建立后再发生错误，通过 `event:error` 通知前端。
- 客户端主动断开时，后端停止继续写入，不将其作为普通系统错误重复输出。

### 8.5 异常处理

| 场景 | 返回码 | 提示示例 |
| --- | --- | --- |
| DTO 校验失败 | 400 | `目的地不能为空；预算不能为空` |
| 请求体缺失 | 400 | `请求体不能为空` |
| JSON 语法错误 | 400 | `请求体不是合法的 JSON` |
| 字段类型不匹配 | 400 | `字段 budget 格式错误，应为数字（当前值：asd）` |
| 接口不存在 | 404 | `接口不存在` |
| 未配置 API Key | 500 | `尚未配置大模型 API Key` |
| 模型调用失败 | 500 | `大模型调用失败（HTTP xxx）` |
| 模型返回非法 JSON | 500 | `大模型返回内容格式异常` |
| 其他未处理异常 | 500 | `服务器内部错误` |

---

## 9. 关键实现说明

### 9.1 为什么既有 DTO 又有模型 JSON

`TravelRecommendDTO` 和 `ChatDTO` 只描述客户端入参，避免直接使用不稳定的 Map 接参，并可以集中维护校验规则。

行程结果当前以 `JsonNode` 返回，是因为模型输出结构主要由提示词约束。这样可以快速联调，但缺少编译期字段约束。如果后续需要持久化、缓存或严格 API 合约，建议增加 `TravelPlanVO`、每日行程 VO 等明确类型，并在返回前做结构校验。

### 9.2 普通响应自动包装

`GlobalResponseAdvice` 实现了 `ResponseBodyAdvice`：

- 普通对象自动包装为 `Result.success(body)`。
- 已经是 `Result` 的响应不重复包装。
- String 返回值手动序列化，避免 Spring 的字符串消息转换器与统一响应对象发生类型冲突。
- SSE 响应不走普通 JSON 包装流程。

### 9.3 大模型调用

`DeepSeekService` 统一封装两类调用：

- `recommend()`：同步请求，要求模型输出 JSON，并将内容解析为 `JsonNode`。
- `chatStream()`：读取上游 SSE，分别回调思考过程和正文增量。

HTTP 客户端当前配置：

- 连接超时：10 秒。
- 读取超时：120 秒。
- 请求鉴权：`Authorization: Bearer <api-key>`。

### 9.4 流式对话为何能立即反馈

后端在请求模型之前先发送 `start` 事件，使浏览器尽早收到响应头。

模型如果先输出 `reasoning_content`，后端会将其转为 `reasoning` 事件，前端展示思考过程摘要；正式 `content` 到达后再切换到正文气泡。这样避免模型思考期间页面长期只有 Loading、最后突然显示整段答案。

### 9.5 前端流式解析

对话页维护一个文本缓冲区：

1. 使用 `TextDecoder` 解码每次读取的二进制数据。
2. 按空行拆分 SSE 报文。
3. 将不完整的最后一段留在缓冲区，等待下一次读取。
4. 解析 `event` 和 `data` 字段。
5. 将增量文本追加到当前 AI 消息。
6. 更新视图并滚动到底部。

思考过程只渲染末尾一段文字，避免长思考内容造成 DOM 过大。

### 9.6 Markdown 与安全处理

正文先对 `&`、`<`、`>` 做转义，再交给 Marked 解析，以降低模型或用户输入中原始 HTML 被直接注入页面的风险。

当前实现适合演示和受控环境。若开放给不受信任的用户，建议进一步引入成熟的 HTML Sanitizer，并完善内容安全策略。

### 9.7 页面布局与滚动

- 根容器使用 Flex 纵向布局。
- 主内容区占满 Tabbar 上方空间，并允许纵向滚动。
- Tabbar 使用正常文档流，不再以 fixed 方式覆盖内容。
- 对话页内部只有消息列表滚动，导航栏和输入栏保持固定位置。
- 输入框位于 Tabbar 上方，并适配底部安全区。

---

## 10. 构建与检查

### 前端生产构建

```bash
cd h5
npm run build
```

构建产物位于 `h5/dist/`。

本地预览构建产物：

```bash
npm run preview
```

### 后端编译与测试

```bash
cd java
./mvnw compile
./mvnw test
```

### 后端打包

```bash
./mvnw package
```

打包后可运行生成的 JAR：

```bash
java -jar target/java-0.0.1-SNAPSHOT.jar
```

---

## 11. 部署注意事项

当前开发环境通过 Vite 代理访问后端。部署到生产环境时需要自行补充：

1. 将 `h5/dist/` 部署到静态服务器或 CDN。
2. 在 Nginx、网关等位置将 `/api` 反向代理到 Spring Boot 服务。
3. 对 SSE 接口关闭代理缓冲，并合理设置读取超时。
4. 前端使用 History 路由，静态服务器需要将未知页面路径回退到 `index.html`，但 `/api` 不应回退。
5. 如果前后端使用不同域名且不经过同源代理，需要额外配置 CORS。
6. 不要把真实 API Key 打包进前端，模型密钥只应保存在服务端。

Nginx 的 SSE 代理通常需要关注以下设置：

```nginx
proxy_buffering off;
proxy_cache off;
proxy_read_timeout 120s;
```

---

## 12. 当前边界与后续改进方向

### 当前边界

- 没有数据库，行程和对话不持久化。
- 没有登录、注册和用户体系，个人中心固定展示游客。
- 收藏、历史记录、设置等入口仍为占位功能。
- 对话目前为单轮请求，后端没有把历史消息发送给模型。
- 刷新页面后，前端内存中的对话会丢失。
- 行程生成是同步等待，生成时间受模型和网络影响。
- 模型生成的票价、开放时间、交通和预算只能作为参考，不能视为实时权威数据。
- 后端对预算和天数目前只做必填校验，尚未完全同步前端的数值范围规则。
- 模型输出虽然要求 JSON，但仍需考虑结构缺失、字段类型变化和生成失败的情况。

### 建议的演进顺序

1. **配置安全**：将 API Key 迁移到环境变量或密钥管理系统，避免把真实密钥提交到版本库。
2. **接口约束**：补充后端数值范围校验，并为行程响应增加明确的 VO 和结构校验。
3. **上下文对话**：增加会话 ID 与消息历史，让模型理解连续追问。
4. **数据持久化**：接入数据库，保存用户、行程、收藏和对话记录。
5. **可靠性**：增加限流、重试、超时、监控和更完善的自动化测试。
6. **内容可信度**：接入实时景点、票价、天气和地图服务，减少模型臆测。
7. **体验优化**：支持行程重新生成、局部调整、分享、导出和骨架屏。

---

## 13. 常见问题

### 前端请求返回 404

检查后端是否已启动，以及是否重启过加载最新代码。开发环境默认请求：

```text
http://localhost:3200/api/travel/...
```

如果后端不在 3200 端口，启动前端时设置 `VITE_API_TARGET`。

### 页面可以打开，但 AI 接口提示未配置 Key

检查 `application.yml` 中的 `llm.api-key`，修改后重启后端。

### 对话长时间只显示 Loading

确认后端已更新并重启到支持 `start` 和 `reasoning` 事件的版本；同时检查反向代理是否启用了响应缓冲。

### 详情页一直显示生成中

行程推荐是同步接口，生成通常需要一段时间。若超过预期，可查看后端日志中的 DeepSeek HTTP 状态码、超时信息或模型返回内容。

### 刷新详情页为什么还能生成

城市、预算和天数保存在 URL Query 中，因此刷新后仍能重新发起请求。但行程结果本身没有缓存，每次进入或刷新都可能重新调用模型并产生费用。

### 为什么对话刷新后消失

消息仅保存在浏览器当前页面内存中，没有本地存储或服务端持久化。

---

## 14. 项目定位

该项目适合作为以下场景的起点：

- Vue 3 + Vant 移动端页面练习。
- Spring Boot 统一响应与全局异常处理示例。
- DeepSeek 普通 JSON 输出与流式输出接入示例。
- SSE + Fetch ReadableStream 前后端联调示例。
- AI 旅行规划产品的交互原型。

它已经具备从首页输入、后端校验、模型调用到结果展示的完整闭环，但在生产使用前仍需要补充密钥管理、数据持久化、上下文会话、权限与限流、自动化测试以及模型内容校验。
