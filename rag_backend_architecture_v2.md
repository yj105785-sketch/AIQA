# 企业级 AI 知识库问答系统：后端原型架构说明 v2

## 1. 文档目标

本文档用于指导快速构建一个满足任务书要求的 **RAG 后端原型**。

目标系统需满足以下能力：

1. 接收 Markdown / Txt 文档内容并导入知识库。
2. 对文档切片并进行向量化存储。
3. 根据用户问题检索最相关的 TopK 文本片段。
4. 将检索结果和会话上下文交给 LLM 生成回答。
5. 以 Streaming 方式返回回答。
6. 支持多轮会话历史查询与清理。
7. 回答必须严格基于提供文档，缺少依据时必须明确说明无法确定。

---

## 2. 建议技术栈

### 2.1 推荐实现

- 语言：Java 17
- Web 框架：Spring Boot 3.x
- 缓存/存储：Redis / Redis Stack
- HTTP 客户端：WebClient
- LLM 接口：OpenAI-compatible Chat Completions API
- Embedding 接口：OpenAI-compatible Embeddings API
- 流式输出：SSE (`text/event-stream`)
- 测试：JUnit 5 + MockMvc + Testcontainers(可选)

### 2.2 原因

这套组合最容易覆盖任务书重点：

- Redis 可同时承担会话存储、chunk 元数据存储、向量检索索引。
- Spring Boot 容易快速完成 REST API + SSE。
- OpenAI-compatible 接口可替换不同模型服务商，便于快速落地。

---

## 3. 总体架构

```mermaid
flowchart TD
    A[Client / Postman / Frontend] --> B[API Layer]
    B --> C[Document Service]
    B --> D[Chat Service]
    C --> E[Chunk Service]
    E --> F[Embedding Service]
    F --> G[Redis Vector Store / Redis Hash]
    D --> H[Session Service]
    D --> I[Retrieval Service]
    I --> G
    D --> J[Prompt Builder]
    H --> G
    J --> K[LLM Client]
    K --> B
```

### 3.1 分层说明

#### API Layer

负责暴露四个接口：

- `POST /api/v1/document/import`
- `POST /api/v1/chat/completions`
- `GET /api/v1/chat/history/{sessionId}`
- `DELETE /api/v1/chat/session/{sessionId}`

#### Document Service

负责文档导入主流程：

- 文本校验
- 调用 chunk 切片
- 调 embedding
- 写入 Redis

#### Retrieval Service

负责：

- 将用户问题向量化
- 在 Redis 中做相似度检索
- 返回 TopK 片段

#### Chat Service

负责：

- 读取会话历史
- 组装 prompt
- 调用 LLM
- 流式返回结果
- 保存本轮问答到会话历史

#### Session Service

负责：

- 查询会话历史
- 清空会话历史
- 长对话压缩/摘要

---

## 4. 两条核心链路

### 4.1 文档导入链路

```text
导入文档 -> 文本标准化 -> 切片 -> 为每个 chunk 生成 embedding ->
写入 Redis(文本/向量/元数据) -> 返回导入结果
```

#### 4.1.1 建议流程

1. 接收文档内容（纯文本字符串）。
2. 去除无效空白、统一换行。
3. 根据段落和长度进行切片。
4. 为每个 chunk 生成唯一 `chunkId`。
5. 调用 embedding 模型生成向量。
6. 将 chunk 文本、文档归属、顺序号、向量写入 Redis。
7. 返回 `documentId`、`chunkCount`、状态信息。

### 4.2 问答链路

```text
用户提问 -> 读取 session 历史 -> 问题向量化 -> 检索 TopK chunks ->
拼接 Prompt -> 调用 LLM -> SSE 流式返回 -> 保存问答历史
```

#### 4.2.1 建议流程

1. 接收 `sessionId`、`question`、`topK`、`stream`。
2. 从 Redis 读取当前 `sessionId` 的历史消息。
3. 对问题做 embedding。
4. 在 Redis 向量索引中检索最相关 TopK chunks。
5. 构建受约束 prompt。
6. 调 LLM 流式生成答案。
7. 将用户问题和最终答案写回会话历史。

---

## 5. 切片策略

任务书要求在架构说明中明确切片策略，因此建议采用以下方案。

### 5.1 原则

- 优先保证语义完整，而不是机械按固定长度截断。
- 控制 chunk 大小，避免过短导致语义不足，过长导致检索噪声。
- 使用 overlap 减少信息断裂。

### 5.2 推荐规则

- 一级切分：按 Markdown 标题、空行、自然段切分。
- 二级切分：若段落过长，再按句号、分号、换行等继续切分。
- chunk 大小：约 300~500 中文字符或 500~800 英文 token 对应文本量。
- overlap：相邻 chunk 保留 50~100 字符。

### 5.3 示例

假设原文很长：

- chunk-001：介绍 Redis 基本概念
- chunk-002：介绍 Redis 数据结构
- chunk-003：介绍 Redis 持久化机制

这样检索命中会更稳定，也便于给出引用来源。

---

## 6. Redis 的具体用途

任务书要求明确说明 Redis 的具体用途，这里建议 Redis 承担四类职责。

### 6.1 Chunk 文本存储

用于保存切片后的原始文本和元数据。

建议字段：

- `chunkId`
- `documentId`
- `title`
- `content`
- `seq`
- `createdAt`

### 6.2 向量存储与向量检索

如果使用 Redis Stack / RediSearch：

- 保存 embedding 向量字段
- 创建向量索引
- 支持 KNN TopK 查询

如果 Redis 环境不支持向量索引：

- 向量仍可存 Redis
- 相似度计算在应用层完成
- 原型阶段依然可接受

### 6.3 会话历史存储

保存多轮消息：

- user message
- assistant message
- 时间戳
- 可选摘要字段

### 6.4 幂等与状态管理

可选用于：

- 导入任务状态
- session 最近访问时间
- 文档去重指纹（如 SHA-256）

---

## 7. Redis Key 设计

为避免代码实现阶段边写边猜，建议预先固定 Redis key 结构。

### 7.1 Chunk 元数据

```text
key: rag:doc:chunk:{chunkId}
type: Hash
fields:
- chunkId
- documentId
- title
- content
- seq
- createdAt
```

### 7.2 Chunk Embedding

```text
key: rag:doc:chunk:embedding:{chunkId}
type: String / JSON
value:
- float[] 序列化结果
```

### 7.3 Chunk 全量索引

```text
key: rag:doc:chunks
type: Set
value:
- chunkId 集合
```

用途：

- Redis 不支持向量索引时，应用层遍历候选 chunk 做 cosine similarity。

### 7.4 文档到 Chunk 的映射

```text
key: rag:doc:{documentId}:chunks
type: List / Set
value:
- chunkId 集合
```

用途：

- 文档重复导入时，便于按 `documentId` 删除旧 chunk。

### 7.5 会话消息列表

```text
key: rag:session:messages:{sessionId}
type: List
value:
- JSON 序列化 ChatMessage
```

### 7.6 会话摘要

```text
key: rag:session:summary:{sessionId}
type: String
```

### 7.7 会话元数据

```text
key: rag:session:meta:{sessionId}
type: Hash
fields:
- updatedAt
- messageCount
```

---

## 8. 检索策略

### 8.1 基础方案

- 对用户问题生成 embedding
- 执行 TopK 相似度召回
- 返回最相关的 3~5 个 chunks

### 8.2 推荐参数

- 默认 `topK = 3`
- 可允许客户端传值，但服务端应限制上限，例如 `maxTopK = 8`

### 8.3 原型阶段的明确口径

为控制复杂度，P0 建议固定以下规则：

- 检索 query 仅使用当前问题
- 会话历史只参与生成，不参与检索 embedding
- 默认全知识库检索
- 预留按 `documentId` 过滤能力，但 P0 不强制实现

### 8.4 可选增强

为了更稳，可以加入简单重排逻辑：

- 先向量召回 Top10
- 再按关键词覆盖率 / 标题匹配 / chunk 长度做轻量重排
- 最终取 Top3~Top5

原型阶段不是必需，但可以作为扩展点。

---

## 9. 生成策略与防幻觉约束

任务书明确要求：回答必须严格基于文档内容，不得脱离事实发挥。

因此必须在 Prompt 层做强约束。

### 9.1 建议 system prompt

```text
你是企业知识库问答助手。

你只能依据“提供的知识片段”回答问题，不允许使用外部知识、常识推断或自行补充。
如果提供的知识片段不足以回答问题，请明确回答：
“根据当前提供的文档，无法确定该问题的答案。”

回答要求：
1. 简洁准确
2. 优先直接回答问题
3. 不要编造未在片段中出现的事实
4. 如有需要，可在答案末尾附上引用的 chunkId
```

### 9.2 Prompt 组装结构

```text
[历史摘要]
{summary}

[最近对话]
{recentMessages}

[知识片段]
[chunkId=...]
{text}

[当前问题]
{question}
```

### 9.3 回答格式建议

可以要求模型返回：

- 直接答案
- 可选 references（命中的 chunkId）

这样便于后续展示“答案可追溯”。

---

## 10. 长对话处理策略

任务书明确要求在设计说明中解释如何处理长对话。

推荐采用“最近窗口 + 历史摘要”方案。

### 10.1 方案

- 保留最近 3~5 轮原始问答。
- 对更早历史压缩成摘要 `sessionSummary`。
- 每次问答时，prompt 中携带：
  - `sessionSummary`
  - 最近几轮消息
  - 当前检索结果
  - 当前问题

### 10.2 优点

- 控制 token 长度
- 保留上下文连续性
- 不至于因为长对话造成 prompt 爆炸

### 10.3 原型最小实现

如果时间有限：

- 先只保留最近 N 轮消息
- 摘要功能保留接口但可延后实现

---

## 11. SSE 流式返回与消息落库策略

这部分是实现时最容易遗漏的细节，建议明确约定。

### 11.1 推荐执行流程

1. 收到 `chat/completions` 请求后，先写入一条 user message。
2. 检索相关 chunks 并组装 prompt。
3. 调用 LLM 流式接口。
4. 服务端边接收 token 边向调用方推送 SSE。
5. 服务端同时在内存中拼接完整 answer。
6. 流正常结束后，一次性写入 assistant message。

### 11.2 异常策略

- 若 LLM 流中断或调用异常：
  - 记录错误日志
  - 原型阶段不写入 assistant message
  - SSE 返回错误事件或直接结束流

### 11.3 推荐 SSE 数据格式

```text
data: {"delta":"根据文档内容，"}

data: {"delta":"Redis 是一种内存数据存储系统..."}

data: {"done":true}
```

可选错误事件：

```text
event: error
data: {"message":"llm stream interrupted"}
```

---

## 12. API 设计草案

以下 JSON 结构可以直接交给实现。

### 12.1 导入文档

`POST /api/v1/document/import`

#### request

```json
{
  "documentId": "doc-001",
  "title": "Redis Guide",
  "content": "# Redis\nRedis is an in-memory data store..."
}
```

#### response

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "documentId": "doc-001",
    "chunkCount": 12
  }
}
```

### 12.2 发起对话

`POST /api/v1/chat/completions`

#### request

```json
{
  "sessionId": "session-001",
  "question": "Redis 的主要特点是什么？",
  "topK": 3,
  "stream": true
}
```

#### 流式返回（SSE）

```text
data: {"delta":"根据文档内容，"}

data: {"delta":"Redis 是一种内存数据存储系统..."}

data: {"done":true}
```

#### 非流式返回（可选调试模式）

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "sessionId": "session-001",
    "answer": "根据文档内容，Redis 是一种内存数据存储系统...",
    "references": [
      {
        "chunkId": "chunk-001",
        "score": 0.91
      }
    ]
  }
}
```

### 12.3 查询会话历史

`GET /api/v1/chat/history/{sessionId}`

#### response

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "sessionId": "session-001",
    "summary": "用户正在询问 Redis 的功能特性。",
    "history": [
      {
        "role": "user",
        "content": "Redis 的主要特点是什么？",
        "timestamp": "2026-04-19T17:00:00"
      },
      {
        "role": "assistant",
        "content": "根据文档内容，Redis 是一种内存数据存储系统...",
        "timestamp": "2026-04-19T17:00:02"
      }
    ]
  }
}
```

### 12.4 清理会话

`DELETE /api/v1/chat/session/{sessionId}`

#### response

```json
{
  "code": 0,
  "message": "session cleared",
  "data": {
    "sessionId": "session-001"
  }
}
```

---

## 13. 幂等与重复导入策略

P0 建议采取最简单稳定的策略：

- `documentId` 允许客户端传入
- 若已存在相同 `documentId`
  - 删除该文档对应旧 chunks
  - 重新完成导入
- 返回最新 `chunkCount`

这样比拒绝重复导入更适合演示和调试。

如果后续要增强，可补充内容 hash 去重。

---

## 14. 建议数据模型

### 14.1 ChunkData

```text
chunkId: String
documentId: String
title: String
content: String
seq: Integer
embedding: float[]
createdAt: Instant
```

### 14.2 ChatMessage

```text
sessionId: String
role: String   // user / assistant
content: String
timestamp: Instant
```

### 14.3 SessionContext

```text
sessionId: String
summary: String
messages: List<ChatMessage>
updatedAt: Instant
```

---

## 15. 建议代码目录

```text
src/main/java/com/example/rag
├── config
│   ├── RedisConfig.java
│   ├── WebClientConfig.java
│   └── SseConfig.java
├── controller
│   ├── DocumentController.java
│   └── ChatController.java
├── dto
│   ├── DocumentImportRequest.java
│   ├── DocumentImportResponse.java
│   ├── ChatRequest.java
│   ├── ChatHistoryResponse.java
│   ├── SessionClearResponse.java
│   └── ApiResponse.java
├── service
│   ├── ChunkService.java
│   ├── EmbeddingService.java
│   ├── RetrievalService.java
│   ├── PromptService.java
│   ├── ChatService.java
│   └── SessionService.java
├── client
│   ├── LlmClient.java
│   └── EmbeddingClient.java
├── repository
│   ├── ChunkRepository.java
│   └── SessionRepository.java
└── model
    ├── ChunkData.java
    ├── ChatMessage.java
    └── SessionContext.java
```

---

## 16. Service 职责拆分

为保证代码边界清晰，建议各模块职责固定如下：

- `ChunkService`
  - 文本标准化
  - 按规则切片
  - overlap 处理

- `EmbeddingService`
  - 调 embedding API
  - 支持批量向量化

- `ChunkRepository`
  - 写入 chunk 元数据
  - 写入 embedding
  - 读取候选 chunk
  - 删除指定文档旧 chunk

- `RetrievalService`
  - 对问题生成 embedding
  - 做 cosine similarity
  - 返回 TopK 结果

- `PromptService`
  - 构造 system prompt
  - 拼接 history / chunks / current question

- `SessionService`
  - 保存消息
  - 查询消息历史
  - 清理会话
  - 获取最近 N 轮消息

- `ChatService`
  - 串联检索、生成、SSE、落库

---

## 17. 对实现的要求

建议明确以下执行策略：

1. 先完成最小可运行链路，不优先做复杂优化。
2. 先保证四个 API 完整可调用。
3. `chat/completions` 默认使用 SSE 流式输出。
4. 对 LLM 回答做严格约束：无依据则返回无法确定。
5. Redis 若不支持原生向量检索，可先采用“Redis 存向量 + Java 应用层计算 cosine similarity”的降级方案。
6. 所有核心流程打印结构化日志，便于演示与调试。
7. 代码中预留未来扩展点：多文档隔离、权限控制、rerank、引用片段回显。

---

## 18. 自测要求

至少覆盖以下用例：

### 18.1 文档导入

- 输入合法文档
- 成功切片
- 成功写入 Redis

### 18.2 检索

- 针对明确问题召回相关 chunk
- TopK 数量正确
- 相似度排序正确

### 18.3 问答

- 能基于检索结果生成答案
- 文档无依据时返回“无法确定”
- SSE 流式返回符合预期

### 18.4 多轮对话

- 第二轮问题能读取上一轮上下文
- history 接口可查看完整会话

### 18.5 会话清理

- 删除后历史为空

---

## 19. 里程碑建议

### P0：必须完成

- 文档导入
- 文本切片
- embedding
- 检索 TopK
- LLM 回答
- SSE 流式输出
- history 查询
- session 清理

### P1：有时间再做

- 历史摘要
- rerank
- chunk 引用回显
- 文档去重指纹
- 多文档过滤

---

## 20. 一句话总结

这是一个标准的 RAG + Redis + SSE + Session Memory 后端原型：

- 文档导入时完成切片和向量化
- 问答时先检索再生成
- 通过 Prompt 约束模型只能基于文档回答
- 用 Redis 同时承载向量、chunk 和 session 数据
- 用 SSE 满足流式输出要求

该方案优先保证任务书要求全部覆盖，并保留足够清晰的扩展路径，适合在有限时间内快速交付与展示。
