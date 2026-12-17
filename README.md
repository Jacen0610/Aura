<div align="center">
  <img src="docs/logo.png" width="120" alt="Aura logo" />
  <h1>Aura</h1>
  <p>全球可用的天气 App + 自建后端服务（Kotlin · Compose · Ktor · 通义千问）</p>
  <p>版本 1.0 · 作者 Jacen、Claude Sonnet 5.5</p>

  <img src="docs/screenshots/weather-day.jpg" width="200" alt="天气页·白天" />
  <img src="docs/screenshots/weather-rain.jpg" width="200" alt="天气页·雨天" />
  <img src="docs/screenshots/air.jpg" width="200" alt="空气页" />
  <img src="docs/screenshots/ask.jpg" width="200" alt="问 Aura" />
</div>

Aura 是一个 Android 天气应用：实时天气、24 小时与 7 天预报、气象预警、空气质量，
以及基于真实数据作答的天气问答「问 Aura」。数据来自和风天气，城市搜索覆盖全球；
App 通过自建代理访问和风与大模型，代理负责 JWT 签名、缓存、限流和付费接口拦截。

> **接手开发（人或 AI）请先读 [接手须知](docs/HANDOVER.md) 和根目录 [AGENTS.md](AGENTS.md) 的硬性规则。**

## 功能

| 端 | 功能 |
|---|---|
| 天气 | 实时天气（光环环抱气温）、气象预警、24 小时温度曲线、7 天温度区间条、紫外线 / 日出日落 / 风向 / 湿度 / 体感 / 能见度 / 气压 / 降水量；天空随天气与当地昼夜变化；未来两小时降水（仅中国城市） |
| 空气 | 多标准 AQI、污染物浓度、24 小时趋势、健康建议 |
| 问 Aura | 天气问答：自然语言提问，基于该城市的实时与预报数据作答；日程天气：未来 7 天日程 × 天气匹配，全本地计算 |
| 定位与城市 | 高德定位 → 系统缓存 → LocationManager 兜底；全球城市搜索；离线快照兜底；下拉刷新 |
| 设置 | 温度单位（°C / °F）；关于（版本、作者、数据来源、开源组件） |
| 后端 | 和风 API 透明代理（JWT 签名、付费接口黑名单、缓存、每 IP 限流与每日出网熔断）+ `/ai/ask` 问答服务 |

更多截图见 [docs/SCREENSHOTS.md](docs/SCREENSHOTS.md)。

## 数据覆盖

和风天气覆盖 200 多个国家和地区。2026-12-17 查证官方文档，并以西雅图在线实测：

| 数据 | 覆盖 | 西雅图实测 |
|---|---|---|
| 实时 / 24 小时 / 7 天预报 | 全球 | 正常 |
| 城市搜索 | 全球 | 正常 |
| 气象预警 | 约 70 个国家和地区，含中国、美国、英国、澳大利亚，不含日本 | 正常（NWS 预警） |
| 空气质量 | 全球；40 多个国家和地区另有本地 AQI，含美国 EPA | 正常（US AQI） |
| 分钟级降水 | **仅中国城市** | HTTP 400 |

海外城市的名称与预警正文是英文原文，和风没有提供译文。已知的海外城市问题见
[已知问题](docs/KNOWN_ISSUES.md#海外城市)。

## 快速开始

```bash
# App（也可用 Android Studio 打开工程）
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug

# 后端
cd Aura-Backend && ./gradlew test && ./gradlew installDist
```

App 需要在 `local.properties` 里配置 `aura.apiBaseUrl`（代理地址）和 `amap.key`（高德 Key）。
完整配置、release 签名与高德 Key 绑定见 [构建与发布](docs/BUILD.md)；
后端配置与运维见 [Aura-Backend/README.md](Aura-Backend/README.md)。

## 文档

| 文档 | 内容 |
|---|---|
| [接手须知](docs/HANDOVER.md) | 必须遵守的规则、外部接口与计费、视觉设计、版本与署名、容易踩的坑 |
| [架构](docs/ARCHITECTURE.md) | 技术栈、系统拓扑与数据流、App 分层、后端结构 |
| [构建与发布](docs/BUILD.md) | 本地配置、测试、release 签名、高德 Key 绑定、混淆 |
| [改动记录](docs/CHANGELOG.md) | 按时间倒序的版本与改动说明 |
| [已知问题](docs/KNOWN_ISSUES.md) | 尚未修复的缺陷、安全与合规事项、体验待办 |
| [截图](docs/SCREENSHOTS.md) | 带说明的应用截图 |
| [AGENTS.md](AGENTS.md) | 项目硬性规则（依赖、付费接口、代理防护、凭据） |

## 作者

- **Jacen** — 发起人，产品与开发：需求、设计取向与实机验证。
- **Claude Sonnet 5.5**（Anthropic）— AI 结对开发：代码与界面设计。

## 关于 APK 分发

本项目不提供 APK 下载：后端使用的和风天气 API 与大模型服务在超出个人用量后会产生
费用，公开分发意味着由项目作者承担所有使用者的调用成本。本项目定位为个人学习与
自用——如果你想体验或基于它学习，欢迎邮件联系我：[jacenwang0610@gmail.com](mailto:jacenwang0610@gmail.com)。

## 分支说明

| 分支 | 用途 |
|---|---|
| `main` | 正统版本：自建后端 + 高德定位 + 通义千问 |
| `legacy/firebase` | 早期基于 Firebase + Gemini 的方案存档。若将来面向海外市场（Google 服务可用环境），可作为定位/AI 侧的参考实现 |
