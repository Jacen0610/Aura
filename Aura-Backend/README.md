# Aura Backend

和风天气 API 的轻量 Ktor 代理与天气问答服务，部署于腾讯云轻量服务器（Ubuntu 26.04 / OpenJDK 25）。
App 不持有任何和风凭据，全部请求经此代理转发；JWT（Ed25519）签名只在本服务内完成。

> 本目录是独立的 Gradle 工程，不参与 Aura Android 工程的构建；源码入库，
> `config.properties`、`secrets/` 与构建产物被 gitignore。

## 职责

1. **透明转发**：路径与参数与和风 API 完全一致，如 `GET /weather/v1/current/39.92/116.41`
2. **JWT 签名**：JDK 原生 Ed25519，Token 有效期 30 分钟，自动续签（规范见
   https://dev.qweather.com/docs/configuration/authentication/ ）
3. **黑名单拦截**：`/v7/tropical/*`、`/v7/ocean/*`、`/v7/solar*`、
   `/solarradiation/*`（台风/海洋/辐照，不在免费范围）一律 403；匹配前先解码并归一化路径，见根目录 `AGENTS.md`
4. **缓存**：上游 200 响应内存缓存 1200 秒（20 分钟）（`X-Cache: HIT/MISS` 响应头可观测）
5. **防护**：每 IP 限流（默认 30 次/分钟）+ 每日真实出网额度熔断（默认 1500 次/天，
   1500×31≈46,500 < 免费额度 50,000/月，保证额度不可能被刷穿）。熔断后缓存 HIT 仍正常返回；
   `/healthz` 不受任何限制
6. **天气问答** `GET /ai/ask?location=经度,纬度&question=…`（问题最长 100 字）：拉取实时、24 小时、7 天与
   空气数据，精简后交给阿里云百炼 `qwen3.7-flash`（**按量付费**）；独立日额度默认 100 次

## 本地开发

```bash
./gradlew test          # 单元测试
./gradlew installDist   # 构建 build/install/AuraBackend/
./gradlew run           # 本地起服务（读 ./config.properties）
```

冒烟测试：

```bash
curl -s http://127.0.0.1:8080/healthz
curl -s 'http://127.0.0.1:8080/weather/v1/current/39.92/116.41' -i        # X-Cache: MISS
curl -s 'http://127.0.0.1:8080/weather/v1/current/39.92/116.41' -i        # X-Cache: HIT
curl -s 'http://127.0.0.1:8080/v7/tropical/storm-list' -i                  # 403
```

## 使用中的和风端点（全部走专属 API Host）

| 端点 | 说明 |
|---|---|
| `/geo/v2/city/lookup` | 城市搜索 / 坐标反查（注意：新路径带 `/geo` 前缀） |
| `/weather/v1/current` `/hourly` `/daily`（路径带 `/{纬度}/{经度}`） | 实时 / 24 小时 / 7 天 |
| `/airquality/v1/current/{lat}/{lon}`（另有 `hourly` `daily`） | 空气质量（**纬度在前**、路径分隔） |
| `/weatheralert/v1/current/{lat}/{lon}` | 气象预警 |
| `/v7/minutely/5m` | 分钟级降水 |

坐标顺序陷阱：城市与分钟降水是 `location=经度,纬度`；天气 v1、预警、空气是路径 `纬度/经度`。
以上接口在和风“天气和基础服务”计费组内（每月前 50,000 次 0 元）。

## 服务器部署

```bash
./deploy/deploy.sh ubuntu@<server-ip>
```

要求：服务器已装 OpenJDK 21+（当前为 25）、腾讯云控制台防火墙已放行 TCP 8080。
部署内容：`build/install/AuraBackend/` → `/opt/aura-backend`，`config.properties`
与 `secrets/qw_private.pem` 同步至该目录（**覆盖服务器上的版本**），systemd 服务名 `aura-backend`。

运维命令：

```bash
sudo systemctl status|restart|stop aura-backend
journalctl -u aura-backend -f          # 看日志（大模型调用失败原因也在这里）
```

## 配置（config.properties，环境变量可覆盖）

| 键 | 环境变量 | 说明 |
|---|---|---|
| `server.port` | `AURA_PORT` | 监听端口，默认 8080 |
| `qw.apiHost` | `QW_API_HOST` | 和风专属 API Host |
| `qw.developerId` | `QW_DEVELOPER_ID` | 开发者 ID（JWT `iss`） |
| `qw.projectId` | `QW_PROJECT_ID` | 项目 ID（JWT `sub`） |
| `qw.credentialId` | `QW_CREDENTIAL_ID` | 凭据 ID（JWT header `kid`） |
| `qw.privateKeyPath` | `QW_PRIVATE_KEY_PATH` | Ed25519 私钥路径（相对 WorkingDirectory） |
| `guard.ratePerMinute` | `AURA_RATE_PER_MINUTE` | 每 IP 每分钟请求上限，默认 30 |
| `guard.dailyUpstreamLimit` | `AURA_DAILY_UPSTREAM_LIMIT` | 每日真实出网（MISS）上限，默认 1500 |
| `guard.llmDailyLimit` | `AURA_LLM_DAILY_LIMIT` | 每日问答次数上限，默认 100 |
| `llm.apiKey` | `LLM_API_KEY` | 百炼 API Key（北京地域）；留空则问答不可用 |
| `llm.baseUrl` | `LLM_BASE_URL` | 默认 `https://dashscope.aliyuncs.com/compatible-mode/v1` |
| `llm.model` | `LLM_MODEL` | 默认 `qwen3.7-flash` |
