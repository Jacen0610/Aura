# 接手须知

> [← 返回 README](../README.md) · [架构](ARCHITECTURE.md) · [构建与发布](BUILD.md) ·
> [改动记录](CHANGELOG.md) · [已知问题](KNOWN_ISSUES.md) · 硬性规则见根目录 [AGENTS.md](../AGENTS.md)

接手开发（人或 AI）请先读完本文，再看改动记录和已知问题。

## 必须遵守

1. **国内可用**：禁止 Google play-services、Firebase 等被墙依赖；新增依赖先确认国内可达。
2. **费用**：台风、海洋、太阳辐射接口从第 1 次调用起收费，禁止调用，代理黑名单不可放宽。
   新增或更换任何外部接口前，先查官方价格页；有费用必须先征得项目负责人同意。
   目前唯一确认过的付费项是问答模型 `qwen3.7-flash`。
3. **代理防护不可移除**：每 IP 限流 30 次/分钟，每日出网熔断 1500 次。
4. **凭据不进 git，也不要贴进聊天**：和风凭据与大模型密钥只放在 `Aura-Backend/config.properties`
   和 `Aura-Backend/secrets/`（均已 gitignore）。
5. **部署由项目负责人执行**：改完后端给出部署与验证步骤即可。
6. **城市范围是全球**（曾短暂限定为中国，已撤回，不要再加回国家限制）。对外表述为“全球可用”，
   但分钟级降水只覆盖中国城市、预警按国家覆盖，见下表。
7. 包名统一 `si.jacen.*`。
8. **界面要与名称、logo 联动**（项目负责人要求），做界面改动前先读下面的“视觉设计”。

## 使用的外部接口

| 接口 | 用途 | 覆盖范围（2026-12-17 查证） | 计费（2026-12-04 查证） |
|---|---|---|---|
| `/weather/v1/current`、`hourly`、`daily`（`/{纬度}/{经度}`） | 实时、24 小时、7 天 | 全球 | 和风“天气和基础服务”组：每月合计前 50,000 次 0 元，超出收费 |
| `/weatheralert/v1/current/{纬度}/{经度}` | 气象预警 | 约 70 个国家和地区（含中国、美国、英国、澳大利亚；不含日本） | 同上 |
| `/v7/minutely/5m?location=经度,纬度` | 分钟级降水 | **仅中国城市**；其他地区返回 HTTP 400（西雅图实测） | 同上 |
| `/airquality/v1/current`、`hourly`（`/{纬度}/{经度}`） | 空气质量 | 全球（QAQI）；40 多个国家和地区另有本地 AQI，含美国 EPA | 同上 |
| `/geo/v2/city/lookup` | 城市搜索与坐标反查 | 200 多个国家和地区 | 同上 |
| 阿里云百炼 `chat/completions`（`qwen3.7-flash`） | 天气问答 | — | **按量付费**：单次输入 32K 以内，输入 0.2、输出 0.8 元/百万 token |
| 高德定位 SDK | 定位 | — | 商用授权条款**尚未核实** |

价格页：[和风](https://dev.qweather.com/docs/finance/pricing/)、
[百炼](https://help.aliyun.com/zh/model-studio/model-pricing)。
和风的价格页按类别列出，没有区分 v1 与 v7。

覆盖范围依据和风官方文档：
[服务与数据](https://dev.qweather.com/en/docs/features/service-and-data/)、
[预警覆盖](https://dev.qweather.com/en/docs/api/warning/alert-coverage/)、
[分钟降水](https://dev.qweather.com/en/docs/api/minutely/minutely-precipitation/)、
[AQI 覆盖](https://dev.qweather.com/en/docs/api/air-quality/aqi-coverage/)。
官方文档里城市总数前后不一致（一处 20 万、一处 50 万），对外只写“200 多个国家和地区”。

## 视觉设计（2026-12-13 起）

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

## 版本与署名

- 版本号在 `app/build.gradle.kts`：`versionName` 写 `1.0` 这样的可读版本；`versionCode`
  = 主版本 × 10000 + 次版本 × 100 + 修订号（1.0 即 10000，1.2.3 即 10203），**只增不减**，否则已安装的手机无法升级。
- 设置页的“关于”区块（`ui/settings/AboutSection.kt`）自动显示版本号、构建号和包名，不用手改；
  作者署名在同文件的 `authors` 列表里增删；数据来源和开源组件文案也在这个文件。
- 作者头像：两人都是自绘的字母头像（光环渐变描边），没有图片资源。
  **没有使用任何 Anthropic / Claude 官方图标**：按 [Anthropic 商标使用规定](https://www.anthropic.com/legal/trademark-guidelines)，
  使用其商标须事先获得批准、不得改动、不得暗示背书；申请邮箱 marketing@anthropic.com。
  拿到书面许可之前不要加。
- 新增依赖时记得同步“开源组件”一栏，并先确认其服务器国内可达（见 AGENTS.md）。

## 容易踩的坑

- **坐标顺序**：天气 v1、预警、空气是路径“纬度/经度”；城市、分钟降水、问答是 `location=经度,纬度`。
  统一用 `Coordinate.latLonPath` / `Coordinate.weatherQuery`。
- **weather v1 的数据形态**：湿度和降水概率是 0~1；能见度单位是米；风向是英文缩写（`lang=zh` 也不翻译）；
  天气代码不分昼夜，夜间图标由 App 按日出日落换算（见 `Mappers.kt`）；请求要带 `localTime=true`。
- **空气逐小时**：结构是 `hours[].forecastTime` + `hours[].indexes[]`，时间是 UTC。
- **城市查无结果**：和风返回 HTTP 400（`no-such-location`），不是空列表。
- **分钟降水只支持中国城市**：其他地区返回 HTTP 400（`data-not-available`），不是空数据。
- **缓存共用**：`AskService` 请求天气的查询串要与 App（Retrofit 参数顺序）逐字一致。
- **大模型请求**：`LlmClient` 的 `Json` 必须保留 `encodeDefaults = true`，否则关闭思考和输出上限不会发出；
  `qwen3.7-flash` 默认开启思考模式。
- **测试样本用真实返回**（`src/test/resources/weather_v1/`）。手写样本曾导致两个功能长期静默失效。
- **离线快照结构变了要换键名**（现为 `weather_snapshot_v1`）。
- **`deploy.sh` 会用本机的 `config.properties` 和私钥覆盖服务器上的**。
