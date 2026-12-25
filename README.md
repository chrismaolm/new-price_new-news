# 硅脉 · SiliconPulse
<img width="2400" height="1267" alt="siliconpulse-screenshots" src="https://github.com/user-attachments/assets/7da45c75-5ab3-4578-a40c-2f50e00d0ff1" />

> 追踪美国上市 AI 与半导体核心资产：行情表现、估值指标与实时中文新闻，一屏掌握。

一款面向 **AI / 半导体产业链** 的 Android 行情与资讯应用，聚焦美国上市的相关公司（如 SMH、QQQ、IWM、AAPL、SPCX、GOOGL 等）及基准 ETF，展示近期股价表现、关键估值与技术指标，并聚合关联公司的最新新闻，通过 Gemini 实时翻译为简体中文。

## 界面预览

![硅脉界面预览：股票行情、个股详情、新闻资讯、个人设置](siliconpulse-screenshots.png)

## 功能特性

| 页面 | 能力 |
|---|---|
| 股票行情 | 233 只标的与市场概览（涨跌分布、均值、站上 MA50 / MA200 占比、避险防御与休市状态）；迷你走势图、现价与涨跌幅；按标签筛选（全部 / 基准 ETF / 上升趋势 / 突破 / 收敛）；按市值、日涨幅、月涨幅、今年以来排序；代码/公司/标签搜索；加入自选 |
| 个股详情 | 现价、当日涨跌与走势图；阶段表现与估值（周涨跌、月涨跌、今年以来、市值、营收增速、毛利率、52 周高点、距离高点、RSI14）；近 48 小时动态；加入自选、查看相关新闻 |
| 新闻资讯 | 全部 / 未读 / 快讯电报 / 市场动态 / 基础设施等分类与未读角标；关联公司标签（SPCX、ANT、TSM、META、AAPL、ETR 等）；Gemini 实时中文精译；已读 / 收藏 / 全部标为已读 / 查看原文；按公司代码跳转相关新闻 |
| 个人设置 | 外观模式（跟随系统 / 浅色 / 深色）；每小时自动更新；Gemini 中文翻译开关；同步全部、全部标为已读、清空缓存；数据源与版本信息；Google 登录 / 退出（支持访客模式直接使用） |

## 技术栈

- **语言与 UI**：Kotlin 2.4.21、Jetpack Compose（BOM 2026.06.01）、Material 3、Navigation Compose、Edge-to-Edge、毛玻璃弹窗（`GlassDialogOverlay`）与悬浮提示（`FloatingToastHost`）
- **架构**：MVVM + 单向数据流（`MainViewModel`、`UiEvent`、StateFlow）+ Repository 层（`SiliconRepository`、`TranslationRepository`）
- **网络与数据**：Retrofit 2.12 + OkHttp 4.10 + Moshi 1.15；数据源为 [Silicon Floor](https://siliconfloor.com/) 公开接口
  - `GET /api/v1/desk?lang=en`：股票榜单、市场概览与标签/分类数据
  - `GET /api/v1/news?limit=60`：最新新闻流
- **本地存储**：Room 2.7（`AppDatabase` / `Daos` / `Entities`）缓存行情与新闻，DataStore Preferences（`UserPreferences`）保存主题、筛选、已读与自选等偏好
- **AI 中文翻译**：Firebase AI Logic（Gemini），以 JSON Schema 结构化批量翻译，保留股票代码与公司通用简称；主模型 `gemini-4-hydrogen`（`ThinkingLevel.LOW`，25s 超时），超时或瞬时错误自动降级至 `gemini-3.5-flash-lite`（`ThinkingLevel.MINIMAL`，35s 超时），支持单条重试
- **账号与安全**：Firebase Auth（Google 登录，Credential Manager + Google ID）、Firebase App Check（Debug 使用 `DebugAppCheckProviderFactory`，Release 使用 `RecaptchaAppCheckProviderFactory`）
- **版本信息**：`applicationId = com.aistudio.siliconpulse.qzkmvx`，`minSdk 24` / `targetSdk 37` / `compileSdk 37`，`versionName 1.0`（`versionCode 1`）
- **权限**：`INTERNET`、`ACCESS_NETWORK_STATE`

## 构建与部署

前置条件：JDK 17+、Android SDK 37、Android Studio 或命令行 Gradle；如需启用 AI 翻译与 Google 登录，需准备 Firebase 项目并开启 **Firebase AI Logic**、**App Check**、**Authentication（Google）**。

```bash
# 1. 将 google-services.json 放入 app/ 目录（已被 .gitignore 忽略）
# 2. Release 包需在 res/values/strings.xml 中配置 recaptcha_site_key
./gradlew assembleDebug          # 构建 Debug APK
./gradlew installDebug           # 安装到设备
./gradlew test                   # 本地单元测试
./gradlew connectedAndroidTest   # 设备/模拟器测试
```

**App Check 调试**：Debug 构建通过 Intent extra `FIREBASE_APPCHECK_DEBUG_TOKEN` 注入调试令牌（`AppCheckInit.kt` 会同步持久化），无需在客户端打包 `GEMINI_API_KEY`——`.env.example` 已注明 Firebase AI Logic 使用 App Check 鉴权。

**发布签名**：`app/build.gradle.kts` 中 release 使用 `my-upload-key.jks`（可用环境变量 `KEYSTORE_PATH`、`STORE_PASSWORD`、`KEY_PASSWORD` 覆盖，keyAlias 为 `upload`），debug 使用 `debug.keystore`。

**数据更新**：应用支持下拉/点击刷新、个人页「同步全部」与「每小时更新」；进入个人页可清空本地缓存。

## 费用与授权

- **应用本身**：仓库内无内购、广告或订阅逻辑，也未附带 `LICENSE` 文件；作为个人/学习项目可自由构建使用，若要开源分发请先补充许可证。
- **数据与 AI 费用**：行情与新闻来自 Silicon Floor 公开接口；Gemini 翻译走 Firebase AI Logic，通过 App Check 鉴权，按 Firebase / Google AI 的免费额度与用量计费（具体以官方定价为准）。访客模式下不登录也可查看行情与新闻。
- **网络成本**：仅使用常规 HTTPS 请求，无自建服务器费用。

## 注意事项

- 行情数据可能延迟或处于「美股休市」状态，新闻与指标**仅供信息展示，不构成投资建议**。
- AI 翻译依赖网络与 Firebase AI Logic 可用性；主模型超时或触发限流时会自动降级，个别条目的翻译可在新闻页重试。
- Release 包若未配置 `recaptcha_site_key`，App Check 初始化会失败，进而影响翻译服务；发布前请确认 Firebase 控制台已启用相应服务。
- 第三方公开接口字段或地址可能调整，届时需同步修改 `SiliconFloorApi.kt` 与 `SiliconFloorModels.kt`。

## 目录结构

```text
.
├── app/
│   ├── build.gradle.kts                 # 应用配置 / 签名 / 依赖
│   └── src/main/
│       ├── AndroidManifest.xml          # 权限与 Activity
│       ├── java/com/example/
│       │   ├── MainActivity.kt          # 三 Tab 导航、主题、App Check 初始化
│       │   ├── AppCheckInit.kt          # Debug / Release App Check 配置
│       │   ├── data/
│       │   │   ├── ai/                  # Gemini 批量中文翻译与降级
│       │   │   ├── local/               # Room 数据库、DAO、实体、偏好
│       │   │   ├── remote/              # Silicon Floor Retrofit 接口与 DTO
│       │   │   └── repository/          # 数据聚合仓库
│       │   └── ui/
│       │       ├── MainViewModel.kt     # 页面状态、事件与业务编排
│       │       ├── auth/                # Google 登录/登出
│       │       ├── components/          # 毛玻璃弹窗、Toast 等
│       │       ├── screens/             # StocksScreen / NewsScreen / ProfileScreen
│       │       ├── theme/               # 深浅色主题
│       │       └── util/
│       └── res/values/strings.xml       # 中文文案
├── metadata.json                         # 应用元数据（硅脉）
├── build.gradle.kts / settings.gradle.kts
└── gradle/libs.versions.toml             # 依赖版本目录
```
