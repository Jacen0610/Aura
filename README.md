<div align="center">
  <img src="docs/logo.png" width="120" alt="Aura logo" />
  <h1>Aura</h1>
  <p>天气应用 + 自建后端服务（Kotlin · Compose · Ktor · 通义千问）</p>
  <p>版本 1.0 · 作者 Jacen、Claude Sonnet 5.5</p>

  <img src="docs/screenshots/weather-day.jpg" width="200" alt="天气页·白天" />
  <img src="docs/screenshots/weather-rain.jpg" width="200" alt="天气页·雨天" />
  <img src="docs/screenshots/air.jpg" width="200" alt="空气页" />
  <img src="docs/screenshots/ask.jpg" width="200" alt="问 Aura" />
</div>

> **接手开发（人或 AI）请先读：[接手须知](#接手须知)、[改动记录](#改动记录)、[已知问题与待办](#已知问题与待办)，
> 以及根目录 [AGENTS.md](AGENTS.md) 的硬性规则。**

## 接手须知

### 必须遵守

1. **国内可用**：禁止 Google play-services、Firebase 等被墙依赖；新增依赖先确认国内可达。
2. **费用**：台风、海洋、太阳辐射接口从第 1 次调用起收费，禁止调用，代理黑名单不可放宽。
   新增或更换任何外部接口前，先查官方价格页；有费用必须先征得项目负责人同意。
   目前唯一确认过的付费项是问答模型 `qwen3.7-flash`。
3. **代理防护不可移除**：每 IP 限流 30 次/分钟，每日出网熔断 1500 次。
4. **凭据不进 git，也不要贴进聊天**：和风凭据与大模型密钥只放在 `Aura-Backend/config.properties`
   和 `Aura-Backend/secrets/`（均已 gitignore）。
5. **部署由项目负责人执行**：改完后端给出部署与验证步骤即可。
6. **城市范围是全球**（曾短暂限定为中国，已撤回，不要再加回国家限制）。
7. 包名统一 `si.jacen.*`。
8. **界面要与名称、logo 联动**（项目负责人要求），做界面改动前先读下面的“视觉设计”。

### 使用的外部接口

| 接口 | 用途 | 计费（2026-12-04 查证） |
|---|---|---|
| `/weather/v1/current`、`hourly`、`daily`（`/{纬度}/{经度}`） | 实时、24 小时、7 天 | 和风“天气和基础服务”组：每月合计前 50,000 次 0 元，超出收费 |
| `/weatheralert/v1/current/{纬度}/{经度}` | 气象预警 | 同上 |
| `/v7/minutely/5m?location=经度,纬度` | 分钟级降水 | 同上 |
| `/airquality/v1/current`、`hourly`（`/{纬度}/{经度}`） | 空气质量 | 同上 |
| `/geo/v2/city/lookup` | 城市搜索与坐标反查 | 同上 |
| 阿里云百炼 `chat/completions`（`qwen3.7-flash`） | 天气问答 | **按量付费**：单次输入 32K 以内，输入 0.2、输出 0.8 元/百万 token |
| 高德定位 SDK | 定位 | 商用授权条款**尚未核实** |

价格页：[和风](https://dev.qweather.com/docs/finance/pricing/)、
[百炼](https://help.aliyun.com/zh/model-studio/model-pricing)。
和风的价格页按类别列出，没有区分 v1 与 v7。

### 视觉设计（2026-12-13 起）

- **光环是母题**：`ui/brand/AuraRing.kt` 是 logo 的矢量复刻（略扁的外椭圆、下移的内圆、底部收口处的光斑）。
  首页环抱气温，空气页作 AQI 仪表，问答页就是 Aura 本人，还用于导航图标、加载、下拉刷新、引导页和署名。
- **天空氛围**：全 App 共用一张背景（`ui/components/SkyBackground.kt`），按天气与城市当地昼夜换色
  （`ui/theme/Sky.kt`），叠加雨、雪、星、云、雾、浮尘效果。页面本身保持透明，内容放在 `GlassCard` 里。
- **只有一套深色方案**：文字恒为白色系，不跟随系统取色与深浅色，保证各家 ROM 观感一致。
  新增天空配色时要保证白字可读。
- **配色**取自 logo：长春花蓝、淡紫、蜜桃、金；金色是强调色与主按钮色。
- **天气图标自绘**（`ui/components/WeatherIcon.kt`），不要用 emoji。
- 顶栏自己处理状态栏间距（`ScreenHeader` + `statusBarsPadding`），`Scaffold` 不再重复添加。
- 环内文字的字体放大上限为 1.1；其余页面跟随系统字体大小。

### 版本与署名

- 版本号在 `app/build.gradle.kts`：`versionName` 写 `1.0` 这样的可读版本；`versionCode`
  = 主版本 × 10000 + 次版本 × 100 + 修订号（1.0 即 10000，1.2.3 即 10203），**只增不减**，否则已安装的手机无法升级。
- 设置页的“关于”区块（`ui/settings/AboutSection.kt`）自动显示版本号、构建号和包名，不用手改；
  作者署名在同文件的 `authors` 列表里增删；数据来源和开源组件文案也在这个文件。
- 作者头像：两人都是自绘的字母头像（光环渐变描边），没有图片资源。
  **没有使用任何 Anthropic / Claude 官方图标**：按 [Anthropic 商标使用规定](https://www.anthropic.com/legal/trademark-guidelines)，
  使用其商标须事先获得批准、不得改动、不得暗示背书；申请邮箱 marketing@anthropic.com。
  拿到书面许可之前不要加。
- 新增依赖时记得同步“开源组件”一栏，并先确认其服务器国内可达（见 AGENTS.md）。

### 容易踩的坑

- **坐标顺序**：天气 v1、预警、空气是路径“纬度/经度”；城市、分钟降水、问答是 `location=经度,纬度`。
  统一用 `Coordinate.latLonPath` / `Coordinate.weatherQuery`。
- **weather v1 的数据形态**：湿度和降水概率是 0~1；能见度单位是米；风向是英文缩写（`lang=zh` 也不翻译）；
  天气代码不分昼夜，夜间图标由 App 按日出日落换算（见 `Mappers.kt`）；请求要带 `localTime=true`。
- **空气逐小时**：结构是 `hours[].forecastTime` + `hours[].indexes[]`，时间是 UTC。
- **城市查无结果**：和风返回 HTTP 400（`no-such-location`），不是空列表。
- **缓存共用**：`AskService` 请求天气的查询串要与 App（Retrofit 参数顺序）逐字一致。
- **大模型请求**：`LlmClient` 的 `Json` 必须保留 `encodeDefaults = true`，否则关闭思考和输出上限不会发出；
  `qwen3.7-flash` 默认开启思考模式。
- **测试样本用真实返回**（`src/test/resources/weather_v1/`）。手写样本曾导致两个功能长期静默失效。
- **离线快照结构变了要换键名**（现为 `weather_snapshot_v1`）。
- **`deploy.sh` 会用本机的 `config.properties` 和私钥覆盖服务器上的**。

## 改动记录

### 2026-12-16 · 1.0 版

- 版本号由 0.1.0 改为 **1.0**（`versionCode` 1 → 10000，换成上面的编码规则，保证高于早期安装包）。
- 设置页“关于”重做为四张卡片：品牌与版本（版本号、构建号、包名）、作者（Jacen、Claude Sonnet 5.5，字母头像）、
  数据与服务（和风天气、高德定位、通义千问及免责说明）、开源组件（Apache License 2.0 说明）。
- 新增 release 签名配置：从 `local.properties` 读取，密钥库放仓库之外；`.gitignore` 补了 `*.jks` 等密钥库后缀；
  release 可单独指定高德 Key（`amap.key.release`）。详见“构建与运行 → 发布构建”。
- **修复 release 构建失败**：此前从未构建过 release，R8 因高德 SDK 引用了缺失的类而报错。补了 R8 建议的
  2 条 `-dontwarn` 和高德官方文档里的 1 条 `-keep`，现可正常构建。
- 展示图重拍：新增白天（`weather-day`）、天气细节（`weather-detail`）、问答的实际回答（`ask`）、设置页“关于”（`about`）
  四张；`weather.jpg` 改名为 `weather-rain.jpg`，旧的 `ai.jpg`（空状态）由 `ask.jpg` 取代。雨天、空气两张是 12-13 在南京拍的，
  其余是 12-16 在悉尼拍的，均为线上实时数据。
- 更正 `AGENTS.md` 项目概况里两处过时描述（AI Tab 已不是占位；`Aura-Backend/` 源码已入库）；硬性规则未动。
- 没有新增依赖，没有改动接口调用。
- 验证：App 58 个单元测试通过；在 API 37 模拟器上确认设置页显示正常、安装包版本为 1.0（10000）；
  release 包（已签名）在模拟器上跑通了启动、定位、天气、空气和问答，无崩溃。
  **尚未在真机上验证。**

### 2026-12-13 · 界面改版

- 全部页面按上面的“视觉设计”重做；新增启动页（光环落在深蓝底上）。
- 天气页补充展示已有数据：24 小时温度曲线、7 天温度区间条、紫外线、日出日落、风向盘、湿度、体感、
  能见度、气压、降水量。没有新增任何接口调用。
- 问答页：提问后问题立即出现；页面标题与导航改为“问 Aura”。
- 顺带修复：状态栏间距重复导致的顶部大片空白；键盘弹出时整页上移（清单补 `adjustResize`）；
  雷阵雨 302/303 与沙尘 507/508 图标错误；降水详情弹层无法滚动；日程页“48 小时”文案（实际 7 天）
  和“永不联网”的不准确表述。
- 验证：App 58 个单元测试通过；在 API 37 模拟器上用模拟数据逐屏检查了多种天气、大字体小屏，
  并用线上接口跑过一遍。**尚未在真机上验证。**

### 2026-12-04

| 提交 | 内容 |
|---|---|
| `20393df` | 黑名单补上现行太阳辐射路径 `/solarradiation/*`（原先漏拦）；匹配前做解码与路径归一化 |
| `ae9c219` | 城市天气从 v7 迁到 weather v1（v7 于 2027-06-01 停服）；AI 上下文精简以免超长截断 |
| `ae9c219` | 修复：24 小时 AQI 不显示；小数型空气指数解析失败；冷启动重新定位覆盖已选城市；定位途中手动选城被覆盖；查无城市误报服务错误 |
| `202e0ef` | 问答模型由智谱 GLM（免费套餐到期）改为百炼 `qwen3.7-flash`；失败原因写入服务器日志；修复请求默认字段未发送 |
| `195bec1` | 分支说明同步；以上内容快进合入 `main` |

行为变化：7 天预报显示降水概率（白天、夜间取大）；实时卡“观测于”改为“数据时间”；
旧版离线天气缓存不再读取；配置键 `glm.*` 改为 `llm.*`。

验证情况：App 51 个、后端 18 个单元测试通过；weather v1 版本经实机验证；
`qwen3.7-flash` 问答链路在开发机上用真实密钥验证通过。线上服务器版本请以实际部署为准。

## 已知问题与待办

以下按代码现状列出，尚未修复。

**功能缺陷**

- 预警只显示一条，且按 `level.length` 挑选（“蓝色”“红色”长度相同），高级别可能被顶掉（`WeatherViewModel`）。
- 切换城市后旧的预警和分钟降水不立即清空；离线快照不区分城市。
- 日程天气查异地城市时调用 `weatherRepository.fetch`，会覆盖本地离线快照。
- 页面已有数据时刷新失败没有任何提示。
- AI 页只在创建时读一次城市，之后切换城市不跟随（`AskViewModel`）。
- 分钟降水卡的结论与数据源概括可能矛盾：正在下雨时结论只看第一段（如“预计 16:30 停止”），
  而概括说间歇性降雨还会持续更久（`MinutelyRainAnalyzer`）。
- 华氏度用整数除法，结果偏小（6°C 显示 42°，应为 43°）。
- `LocationListener` 只实现 `onLocationChanged`，Android 10 上有崩溃风险（未实测）。
- 国外城市：24 小时 AQI 显示手机时区时间；“今天/明天”按手机日期判断。
- 任何 HTTP 502 都提示“后端服务不可用”，包括仅大模型失败的情况。
- AI 请求空气数据的缓存键带多余的 `?`，与 App 的空气请求不共用缓存。

**安全、隐私与合规**

- 代理没有鉴权，知道地址的人可消耗天气额度和付费的问答额度。
- 明文 HTTP。
- 日程地点文字会发到服务器查城市，并进入访问日志（页面已如实说明，日志仍会记录）。
- 启动时直接声明用户已同意高德隐私协议，没有弹窗。
- systemd 未指定 `User=`；日额度计数只在内存里，服务重启即清零。

**体验**

- 回到前台不自动刷新；启动时不先显示缓存。
- 选定城市后没有“重新定位”入口；不支持多城市。
- 缓存统一 20 分钟，对预警和分钟降水偏长。
- 背景与光环是持续动画，耗电与低端机帧率尚未在真机上测量。
- 问答非流式；可做流式输出。
- 国外城市的名称与气象预警正文是英文原文（和风没有提供译文），会和中文界面混排。
- 候选功能：每日一句话、时机建议卡、拍照识云、桌面小部件、HTTPS 域名。

**发布**

- release 包还没在真机上验证过（模拟器上已跑通启动、定位、天气、空气、问答）。
- 高德 Key 的“发布版安全码 SHA1”必须与 release 密钥库的指纹一致，否则 release 下高德定位失败、回退到系统定位
  （见“构建与运行 → 发布构建”）。

## 应用截图

天气页：光环环抱实时气温，天空随天气与城市当地的昼夜换色。

| 白天 | 雨天 | 细节指标 |
|:---:|:---:|:---:|
| <img src="docs/screenshots/weather-day.jpg" width="240" alt="天气页·白天" /> | <img src="docs/screenshots/weather-rain.jpg" width="240" alt="天气页·雨天" /> | <img src="docs/screenshots/weather-detail.jpg" width="240" alt="天气页·细节指标" /> |
| 悉尼清晨 | 南京傍晚：雨滴与未来两小时降水 | 紫外线、日出日落、风向盘、湿度、体感、能见度、气压、降水量 |

| 空气页 | 污染物分级详情 | 问 Aura | 设置 · 关于 |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/air.jpg" width="180" alt="空气页" /> | <img src="docs/screenshots/air-detail.jpg" width="180" alt="污染物分级详情" /> | <img src="docs/screenshots/ask.jpg" width="180" alt="问 Aura" /> | <img src="docs/screenshots/about.jpg" width="180" alt="设置·关于" /> |
| 光环即 AQI 仪表，附健康建议与污染物 | 点击卡片查看国标 HJ 633-2012 分级区间 | 自然语言提问，基于该城市的真实数据作答 | 版本、作者、数据来源、开源组件 |

## 功能总览

| 端 | 功能 |
|---|---|
| App · 天气 Tab | 实时天气（光环环抱气温）+ 气象预警 + 未来两小时降水 + 24 小时温度曲线 + 7 天温度区间条 + 紫外线 / 日出日落 / 风向 / 湿度 / 体感 / 能见度 / 气压 / 降水量；天空随天气与当地昼夜变化；三级定位（高德/缓存/系统）；全球城市搜索；离线快照兜底；下拉刷新 |
| App · 空气 Tab | 多标准 AQI + 污染物浓度卡片（点击查看国标 HJ 633-2012 分级区间）+ 24h AQI 趋势 + 健康建议 |
| App · 问 Aura | **天气问答**：自然语言提问，基于该城市实时与预报数据作答；右上角进入**日程天气**（未来 7 天日程 × 天气匹配，全本地计算） |
| App · 设置 | 温度单位（°C / °F）；关于：版本与构建号、作者、数据来源与免责说明、开源组件 |
| 后端 | 和风天气 API 透明代理（JWT 签名、付费接口黑名单、缓存、限流与日额度熔断）+ `/ai/ask` 问答服务（上下文组装 + 通义千问生成） |

## 技术栈

| 层 | 技术 |
|---|---|
| App UI | Jetpack Compose + Material 3（固定品牌深色方案）、Canvas 自绘、Navigation Compose、单 Activity UDF |
| App 架构 | Hilt (KSP) 依赖注入；ViewModel + StateFlow；三层架构（UI / Domain / Data） |
| App 数据 | Retrofit + kotlinx-serialization；DataStore（偏好 + 离线快照） |
| 定位 | 高德定位 SDK（主）→ 系统缓存 → LocationManager 双通道（兜底） |
| 后端 | Kotlin + Ktor 3.6（CIO）；kotlinx.serialization；systemd 部署 |
| AI | 阿里云百炼 通义千问（模型可配置，当前 qwen3.7-flash，按量计费） |
| 测试 | App 58 个单元测试；后端 18 个单元测试 |

## 系统拓扑与数据流

```
┌── Android 设备 ──────────────────────────────────────────────┐
│  Aura App（si.jacen.aura）                                   │
│                                                              │
│  定位：高德 SDK ──WiFi/基站指纹──→ 高德国内服务（直连，秒级）  │
│                                                              │
│  天气/空气/问答：HTTP ──────────┐                             │
└────────────────────────────────┼─────────────────────────────┘
                                 ▼
┌── 自建后端（Ktor，腾讯云，:8080）─────────────────────────────┐
│  /weather/* /geo/* /airquality/*  透明转发 → 和风天气 API      │
│      ├ 路由黑名单（付费接口 403）                             │
│      ├ 20 分钟内存缓存（X-Cache: HIT/MISS）                   │
│      ├ 每 IP 限流 30 次/分钟                                  │
│      └ 每日真实出网 ≤ 1500 次（免费额度不可击穿）             │
│                                                              │
│  /ai/ask   问答服务                                           │
│      ├ 并行拉取 4 组天气上下文（复用缓存与额度）              │
│      ├ LLM 独立日额度（默认 100 次/天）                       │
│      └ 通义千问生成（仅依据数据作答，禁止编造）              │
└──────────────────────────────────────────────────────────────┘
```

### 流程 1 · 定位（冷启动，无保存城市时）

```
权限请求 → ① 高德 SDK 单次定位（≤12s，WiFi/基站指纹，室内秒级）
        失败 → ② 系统缓存位置（1 小时内有效）
        失败 → ③ LocationManager：GPS + 网络双通道并发（≤60s，适配各 ROM）
→ 坐标 → 后端 Geo 反查城市（/geo/v2/city/lookup）→ 写入 DataStore
→ 此后启动直接使用已存城市，定位不再是必经路径
```

高德 SDK 的原理：采集周围 WiFi/基站指纹发送高德国内服务器，与数亿设备累积的指纹
数据库匹配返回坐标。数据库与链路均在国内，无 Google 依赖，国行与国际版设备通用。

### 流程 2 · 天气与空气数据

```
App 请求（下拉刷新 / 切换城市 / 打开空气页）
→ 后端：黑名单检查 → 缓存查询（20 分钟内命中则零出网直接返回）
       → 未命中：扣减日额度 → Ed25519 JWT 签名 → 转发和风 → 解压返回并写缓存
→ App：DTO 解析 → 坐标顺序归一（Coordinate 统一处理"经,纬"与"纬/经"差异）
       → 渲染；成功的同时持久化离线快照
→ 请求失败：页面无数据时显示快照与离线横幅，无快照则显示错误与重试
```

缓存对账本的意义：和风观测数据约 10~20 分钟更新一轮，20 分钟缓存让单城市单接口的
出网上限从每天 288 次降至 72 次；配合日额度熔断限制月度消耗（计数在内存中，重启清零）。

### 流程 3 · 天气问答

```
用户提问 → /ai/ask?location=经,纬&question=…
→ 后端：IP 限流 → 并行获取 实时/24h/7d/空气质量 四组上下文并精简（WeatherContext）
       → LLM 额度检查 → 通义千问生成（系统提示词约束：只依据数据、引用具体时间与数字、
         数据不足时如实说明）
→ 返回 {answer, generatedAt} → App 以对话卡片展示
超时设计：后端最坏 ~92s（重试 2×45s）< App 读超时 120s，链路对齐不出现"App 先放弃"
```

### 流程 4 · 日程天气（日历感知）

```
开关（按需请求 READ_CALENDAR）→ 直查系统日历 Events 表（未来 7 天，跳过重复规则日程）
→ 全本地双层匹配引擎：
    · 24 小时内的定时日程 × 逐小时数据：时段降雨 ≥50% / 温差 ≥6° / 户外关键词遇高温严寒
    · 全天或更远的日程 × 7 天日预报：日级降雨概率 / 昼夜温差 / 户外高温
    · 跨城提醒：事件地点文字 → Geo 反查异地城市（仅传地点文字，日程标题不出网）
→ 产出：洞察卡片 + "天气平稳"日程列表
```

读取目标是 Android 系统 Calendar Provider（日历中枢）：凡写入系统日历的 App
（厂商系统日历、Google 日历、Outlook、滴答清单等）的日程均可读。注意 Google 账户
日程需系统同步完成后才进入本地日历库（国行设备的厂商日历同步走国内服务，无此依赖）。

### 流程 5 · 离线兜底（贯穿全 App）

```
加载失败且页面无数据 → 显示 DataStore 中最近一次快照 + 离线横幅
页面已有数据时刷新失败 → 保留原数据（目前没有提示，见已知问题）
全新安装且无快照 → 错误提示与引导（定位重试 / 手动搜索城市）
```

## App 分层与包结构

```
si.jacen.aura
├── ui/            Compose 界面（weather / air / ask / calendar / search / settings）
│                  brand/ 光环与字标 · components/ 天空、玻璃卡、天气图标 · theme/ 配色
│                  settings/AboutSection.kt 关于页（版本、作者、数据来源、开源组件）
├── domain/        纯 Kotlin：模型（Coordinate 坐标归一等）、仓库接口、
│                  UseCase、CalendarInsightEngine（双层匹配，全本地）
├── data/
│   ├── network/   AuraApi（Retrofit）+ DTO + 映射
│   ├── location/  LocationClient（三级定位链，含 AuraLocation 诊断日志）
│   ├── calendar/  CalendarReaderImpl（系统日历 Events 直查）
│   ├── local/     SettingsDataStore（单位/城市/快照/开关）
│   └── repository/仓库实现
├── util/          DayCycle（昼夜）· WeatherKind（天气类别）· WeatherVisuals · AirStandards ·
│                  MinutelyRainAnalyzer · ErrorDisplay
└── di/            Hilt 模块
```

## 后端结构（Aura-Backend/）

```
Main.kt            路由注册（/healthz、/ai/ask、透明转发）与组装
AskService.kt      问答：上下文并行拉取 + 大模型调用 + 额度控制
WeatherContext.kt  精简天气数据供 LLM 使用
LlmClient.kt       通义千问客户端（OpenAI 兼容、关闭思考、重试、独立超时）
QWeatherJwt.kt     Ed25519 JWT 签名（Token 缓存与自动续签）
TtlCache.kt        内存 TTL 缓存
Guard.kt           每 IP 限流 + 和风/LLM 双日额度熔断
ProxyRules.kt      付费接口黑名单（台风/海洋/辐照 → 403）
deploy/            systemd 服务与一键部署脚本
```

配置经 `config.properties` 提供（和风凭据、大模型密钥/型号/地址、限流阈值等，
环境变量可覆盖；`config.properties.example` 为模板）。

## 构建与运行

```bash
# App（Android Studio 打开工程即可；命令行）
./gradlew :app:testDebugUnitTest     # 单元测试
./gradlew :app:assembleDebug

# 本地配置 local.properties：
#   sdk.dir=...
#   aura.apiBaseUrl=http://<server-ip>:8080
#   amap.key=<在高德开放平台申请的 Android Key，绑定包名与签名 SHA1>
#   # 以下为发布（release）签名与 release 专用高德 Key，详见下文“发布构建”
#   aura.keystore.path=/绝对路径/aura-release.jks
#   aura.keystore.password=...
#   aura.key.alias=aura
#   amap.key.release=<可选：release 专用的高德 Key；缺省沿用 amap.key>

# 后端
cd Aura-Backend
./gradlew test               # 单元测试
./gradlew installDist        # 构建
./deploy/deploy.sh <user@server-ip>   # 部署（需服务器 OpenJDK 21+）
```

后端配置项与运维命令见 [Aura-Backend/README.md](Aura-Backend/README.md)。

### 发布构建（release）

- **怎么出包**：Android Studio 的 Build Variants 里选 `release` 再 Run；或
  `./gradlew :app:assembleRelease`，产物在 `app/build/outputs/apk/release/app-release.apk`。
  release 开启 R8 压缩混淆、关闭调试，性能和耗电以它为准（debug 版明显偏慢）。
- **签名**：由 `local.properties` 的 `aura.keystore.*` 提供（见上面的配置块）。没配置或密钥库文件不存在时
  release 仍能构建，但产物是**未签名包，装不上手机**。不上 Play Store 也要签名，用自己生成的密钥库即可。
- **密钥库不进 git**：文件放在仓库之外（本机是 `~/.android/aura-release.jks`），`.gitignore` 已忽略
  `*.jks` / `*.keystore` / `*.p12` / `*.pfx`，口令只写在已被忽略的 `local.properties`。
  **密钥库或口令丢了，已安装的版本就无法升级（只能卸载重装）**，请连同口令备份到安全的地方（如密码管理器）。
  查看签名指纹：`apksigner verify --print-certs app-release.apk`。
- **高德 Key 绑定签名指纹**：release 与 debug 的签名不同。高德的 Key 表单有“发布版安全码 SHA1”和“调试版安全码 SHA1”两栏
  （见[官方说明](https://lbs.amap.com/api/android-location-sdk/guide/create-project/get-key)），把 release 的指纹填进发布版一栏，
  `amap.key` 就能 debug / release 通用。官方页面没写如何修改已有的 Key；控制台改不了的话，就新建一个同时填两栏的 Key。
  `amap.key.release` 只在想让 release 用另一个 Key 时才填。没绑上时 release 下高德定位失败，自动回退到系统定位。
  换了密钥库就要重新绑定。
- **混淆规则**在 `app/proguard-rules.pro`。升级高德 SDK 或新增依赖后，务必重新跑一次 `assembleRelease`
  并在设备上走一遍定位、天气、空气、问答（这几条链路都经过反射或序列化）。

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
| `feature/ui-aura` | 1.0 版：界面改版（天空氛围）、设置页“关于”、release 签名。尚未合入 `main`，待真机验证 |
| `legacy/firebase` | 早期基于 Firebase + Gemini 的方案存档。若将来面向海外市场（Google 服务可用环境），可作为定位/AI 侧的参考实现 |
