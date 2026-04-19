# AIQA

企业级 AI 知识库问答系统后端原型，基于 Spring Boot + Redis + OpenAI-compatible API。

当前版本已具备：

- 文档导入
- 文本切片
- embedding 向量化
- 应用层 TopK 语义检索
- 基于检索片段的问答生成
- SSE 流式返回
- 会话历史查询
- 会话清理

## 1. 运行环境

- Java 17+
- Maven 3.9+
- Redis 6+

## 2. 配置方式

默认配置文件：

- [`src/main/resources/application.yml`](C:\Users\jjjj\task\src\main\resources\application.yml)

启动前建议设置以下环境变量：

```powershell
$env:EMBEDDING_BASE_URL="https://api.openai.com/v1"
$env:EMBEDDING_API_KEY="your-embedding-api-key"
$env:EMBEDDING_MODEL="text-embedding-3-small"

$env:LLM_BASE_URL="https://api.openai.com/v1"
$env:LLM_API_KEY="your-llm-api-key"
$env:LLM_MODEL="gpt-4o-mini"
```

如果 embedding 和 chat 共用同一套 OpenAI-compatible 服务，也可以填同一组地址和 key。

如果当前环境不能直连外部模型，可以开启本地 mock 模式：

```powershell
$env:AIQA_MOCK_ENABLED="true"
```

mock 模式下：

- 不调用真实 embedding 接口
- 不调用真实 chat 接口
- 用本地伪向量和伪回答跑通导入、检索、会话、SSE 主链路

Redis 默认配置：

```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
      timeout: 3s
```

## 3. 启动项目

先确保 Redis 已启动，再在项目根目录执行：

```powershell
mvn spring-boot:run
```

默认端口：

- `http://localhost:8080`

## 4. 接口说明

### 4.1 导入文档

`POST /api/v1/document/import`

示例：

```powershell
curl -X POST "http://localhost:8080/api/v1/document/import" `
  -H "Content-Type: application/json" `
  -d '{
    "documentId": "doc-001",
    "title": "Redis Guide",
    "content": "# Redis\nRedis is an in-memory data store. Redis supports persistence and replication."
  }'
```

### 4.2 发起对话（流式）

`POST /api/v1/chat/completions`

示例：

```powershell
curl -N -X POST "http://localhost:8080/api/v1/chat/completions" `
  -H "Content-Type: application/json" `
  -d '{
    "sessionId": "session-001",
    "question": "Redis 的主要特点是什么？",
    "topK": 3,
    "stream": true
  }'
```

### 4.3 发起对话（非流式）

```powershell
curl -X POST "http://localhost:8080/api/v1/chat/completions" `
  -H "Content-Type: application/json" `
  -d '{
    "sessionId": "session-001",
    "question": "Redis 的主要特点是什么？",
    "topK": 3,
    "stream": false
  }'
```

### 4.4 查询会话历史

`GET /api/v1/chat/history/{sessionId}`

示例：

```powershell
curl "http://localhost:8080/api/v1/chat/history/session-001"
```

### 4.5 清理会话

`DELETE /api/v1/chat/session/{sessionId}`

示例：

```powershell
curl -X DELETE "http://localhost:8080/api/v1/chat/session/session-001"
```

## 5. 当前实现说明

### 已完成

- 文档重复导入时按 `documentId` 覆盖旧数据
- Redis 保存 chunk、embedding、session 历史
- 检索采用应用层 cosine similarity
- `stream=true` 时返回 SSE
- 无命中片段时直接返回：
  - `根据当前提供的文档，无法确定该问题的答案。`

### 当前限制

- 尚未做 Redis Stack 原生向量索引
- 尚未做历史摘要压缩
- 尚未做 rerank
- 尚未做按 documentId 检索过滤
- 尚未做完整联调异常分级

## 6. 测试

执行：

```powershell
mvn test
```

当前已覆盖：

- Spring 上下文启动
- chunk 切分基础行为
- cosine similarity 基础行为

## 7. 建议联调顺序

1. 启动 Redis
2. 配置环境变量
3. 启动 Spring Boot
4. 导入测试文档
5. 发起一个命中文档的问题
6. 发起一个文档无答案的问题
7. 查看 history
8. 清理 session
