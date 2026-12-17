# 构建与发布

> [← 返回 README](../README.md) · [接手须知](HANDOVER.md) · [架构](ARCHITECTURE.md)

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

后端配置项与运维命令见 [Aura-Backend/README.md](../Aura-Backend/README.md)。

## 发布构建（release）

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
