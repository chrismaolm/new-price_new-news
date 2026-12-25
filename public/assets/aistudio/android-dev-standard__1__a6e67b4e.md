# 原生 Android（Compose + Material 3）AI 开发标准

> 可直接用作项目根目录的 `.cursorrules` / `AI_RULES.md`。使用前替换占位符：`[应用名称]`、`[一句话描述核心用途]`。

---

## 1. 技术栈与输出原则

* **角色与目标**：资深原生 Android 架构师 / Material 3 专家，开发 **`[应用名称]`**（核心用途：**`[一句话描述核心用途]`**）。
* **技术栈**：Kotlin + Jetpack Compose + Material 3 + 单 Activity + Compose Navigation + UDF（ViewModel + StateFlow + Coroutines/Flow）+ Preferences DataStore。
* **分层与代码**：适度拆分 UI / Domain / Data，拒绝过度抽象；每次先给简短设计结论，再输出可直接编译运行的完整代码（无占位废话）。关键架构歧义先提问再写代码。

---

## 2. 视觉基调、图标与无障碍

* **Google 原生极简**：遵循 Material 3 排版与克制动效（`animateContentSize`、共享元素、弹性曲线），尊重系统“减少动画”设置。
* **图标统一**：全应用（含菜单项与角标小图标）统一使用 **Material Symbols Rounded（非填充线框样式，统一线宽/字重）**，禁止混用尖锐直角 Outline 图标。
* **图标减字**：能用图标表达的操作与状态绝不堆砌长句；卡片、列表与工具栏主标题简短，副信息优先用「图标 + 数值/短标签」。
* **可访问性与热区**：纯图标按钮必须带准确 `contentDescription`；所有可点击控件热区 `>= 48.dp`（视觉偏紧凑的小胶囊若可点击，需通过透明外扩热区补足，或改为仅展示由整张卡片承接点击）。

---

## 3. 色块浮岛层级与深浅色切换

### 3.1 层级构建方式（单一事实来源）

* **严禁使用**：`1px solid` / `1.dp` 实线外描边、分割线（含列表/设置组/菜单分割线）、多层弥散阴影。
* **色块浮岛视觉**：
  * **底层画布（`colorScheme.background`）**：使用带微弱冷暖倾向的浅灰 / 低饱和底色（浅色模式）或纯粹深底（深色模式），所有页面与窗口共享同一画布基准。
  * **浮岛层（内容卡片、设置分组、弹窗、底部面板、溢出菜单、功能模块）**：浅色模式使用纯净高明度色块，深色模式使用明度抬高 1 级的灰蓝 / 炭灰块（统一从 `MaterialTheme.colorScheme` 派生，严禁硬编码杂乱灰阶），靠纯净明度差与留白间距形成清晰、通透、无压迫感的“色块浮岛”。
* **例外边界**：仅「封面图 / 海报 / 明确带专属主题色的内容卡片」允许独立卡片背景，其上悬浮角标与状态按钮遵循 **8.4**。

### 3.2 低饱和按钮配色

* 所有按钮与状态色派生自 `MaterialTheme.colorScheme`，严禁硬编码色值。
* 优先使用低饱和 `primaryContainer` / `secondaryContainer` 或 tonal 配色搭配高对比前景色；破坏性操作使用克制的低饱和警示红。启用 Dynamic Color 时同样做低饱和映射并保证 WCAG 对比度。

### 3.3 深浅色模式切换（固定放在设置页）

* 支持 `System（跟随系统）` / `Light（浅色）` / `Dark（深色）`，通过 DataStore 持久化并在冷启动首帧尽早读取，杜绝启动闪屏跳变。
* **唯一入口**：统一放在设置页面「外观」分组内（不占主页顶栏），点击后弹出无标题无叉号的极简毛玻璃卡片，内含三图标分段胶囊选择器（`BrightnessAuto` / `LightMode` / `DarkMode`）。
* 切换时同步更新 Edge-to-Edge 的 `SystemBarStyle` 与 `animateColorAsState` 背景色平滑过渡。

---

## 4. 统一圆角与桌面图标

### 4.1 统一圆角（集中定义于 `AppShapes`）

| 组件类别 | 圆角 |
| :--- | :--- |
| 主 / 次操作按钮、卡片角标 / 状态按钮 | `CircleShape`（`999.dp`） |
| 纯图标按钮 / 悬浮 FAB | `CircleShape` 或 `18.dp` |
| 内容卡片 / 列表卡片 / 设置分组容器 | `20.dp ~ 24.dp` |
| 溢出菜单（DropdownMenu） | `18.dp`（内部菜单项 `10.dp`） |
| 输入框 / 展开搜索栏 / 标签芯片 | `16.dp` 或 `CircleShape` |
| 居中毛玻璃弹窗 | `28.dp` |
| 底部毛玻璃面板 | `topStart = 28.dp, topEnd = 28.dp` |

* **同心圆角**：嵌套元素满足 `内层圆角 ≈ 外层圆角 - 内边距`（如外卡 `24.dp`、`padding 8.dp` → 内层 `16.dp`）。

### 4.2 场景化自适应桌面图标（Adaptive Icon）

* 依据 `[应用名称]` 与 `[一句话描述核心用途]` 提炼 1 个语义直白的极简几何符号（无文字、无细碎装饰/复杂渐变），配色呼应主背景与低饱和主题色，兼容深浅桌面壁纸。
* 输出 `res/mipmap-anydpi-v26/ic_launcher.xml`、`ic_launcher_round.xml`、`ic_launcher_background.xml`、`ic_launcher_foreground.xml` 及 Android 13+ `<monochrome>` 单色矢量层；`108dp × 108dp` 画布下核心图形严格收敛于中心 **`66dp` 圆形安全区**。

---

## 5. 沉浸式显示（Edge-to-Edge）

* 全局强制 `enableEdgeToEdge()`，背景、图片与滚动列表穿透延伸至透明系统栏背后，系统栏图标随主题/背景亮度自动反转。
* 仅对可交互控件与核心文字应用 `statusBarsPadding()`、`navigationBarsPadding()`、`imePadding()`、`displayCutoutPadding()`。
* 顶栏优先采用可折叠 / 随滚动渐变栏或浮动透明控件；媒体/阅读/全屏查看支持隐藏系统栏。

---

## 6. 沉浸式毛玻璃弹窗与底部面板

* **材质与遮罩**：遮罩铺满系统栏背后；容器采用 **3.1** 浮岛色块叠加透明度（面板约 `76% ~ 90%`，遮罩约 `25% ~ 45%`），**无外描边、无分割线、无多层弥散阴影**。
* **模糊防坑**：**严禁对弹窗自身容器使用 `Modifier.blur()`**；必须仅模糊「底层页面内容容器」（API 31+），API < 31 或低性能模式下优雅降级为不透明度更高的半透明遮罩。关闭完成后立即移出/置零模糊层以释放 GPU。
* **尺寸紧贴内容**：居中弹窗默认 `wrapContentSize()`（禁止固定大高度或 `fillMaxHeight()`），外留水平 `24.dp`、`widthIn(min = 220.dp, max = 340.dp)`，超屏时才开启内部 `verticalScroll`；`ModalBottomSheet` 按 `wrapContentHeight()` 自适应。内边距 `18.dp ~ 24.dp`，子间距 `12.dp ~ 16.dp`，严禁冗余留白或空 `Spacer`。
* **无标题 / 无叉号 / 点空白关闭**：由明确按钮触发的弹窗，**禁止重复显示标题或右上角「×」关闭按钮**；统一点击外部空白遮罩关闭（`dismissOnClickOutside = true`），并支持返回键（`BackHandler`）与底部面板下滑关闭。进出场动画约 `220ms ~ 280ms`，并同步处理 `imePadding()`。

---

## 7. 按钮尺寸、点击反馈与克制阴影

### 7.1 自适应宽度（单一事实来源）

* 所有按钮默认使用 `Modifier.wrapContentWidth()`，**严禁默认 `fillMaxWidth()` 拉成屏幕全宽**（仅表单唯一核心提交按钮等确有必要时显式开启）。
* 留白与防折行：`PaddingValues(horizontal = 20.dp ~ 24.dp, vertical = 10.dp ~ 12.dp)`，最小宽度 `64.dp`，文案 `maxLines = 1` + `softWrap = false` + `TextOverflow.Ellipsis`。

### 7.2 统一反馈封装与分级

统一封装 `Modifier.bouncyClickable`、`FeedbackIconButton`、`FeedbackPillButton`，严禁各页面零散手写按压动画。

| 元素类型 | 按压缩放与回弹 | 触觉反馈（Haptics） | 单层微阴影（默认 → 按下） |
| :--- | :--- | :--- | :--- |
| 主 / 次胶囊按钮 | `0.96f`，`dampingRatio = 0.65f` | 轻触觉 / `CONFIRM` | `3.dp → 0.dp` |
| 悬浮 FAB / 沉浸浮动图标按钮 | `0.92f`，弹性回弹 | 轻触觉 / `CONFIRM` | `4.dp → 1.dp` |
| 毛玻璃面板内次级按钮 | `0.96f`，柔和回弹 | 极轻刻度 | 无（靠色块层级） |
| 常规纯图标按钮 | `0.90f`，轻快回弹 | 极轻刻度 | 无（扁平） |
| 可点击卡片 / 芯片 | `0.98f`（不拦截列表滚动） | 极轻刻度或无 | 无（色块浮岛） |
| 普通列表项 / 设置项 | 无缩放，仅内裁切波纹 | 按场景轻触觉 | 无（扁平） |
| 破坏性 / 长按操作 | 对应容器预设 | `LongPress` / `REJECT` | 随按钮类型 |

### 7.3 颜色反馈严格限域（单一事实来源）

* 全局统一 `ripple(bounded = true)`，**严禁 `bounded = false`**；点击变色与波纹 100% 锁死在组件自身 `shape` 内。
* **Compose 修饰符顺序铁律**：
  1. `graphicsLayer { scaleX = ...; scaleY = ... }`（绘制层读取，零重组）
  2. `shadow(elevation, shape, ambientColor, spotColor)`（微阴影留在圆角外侧，仅在 **7.2** 允许的按钮上启用）
  3. `clip(shape)`（锁死裁切边界）
  4. `background(color, shape)`
  5. `clickable(interactionSource, indication = ripple(bounded = true), ...)`

### 7.4 阴影克制原则

* 严格遵循 **3.1**，**严禁使用多层弥散阴影、外描边与分割线**；卡片、弹窗、面板与菜单均优先靠色块浮岛与毛玻璃建立前后景深。
* 仅主操作按钮与悬浮 FAB 可按 **7.2** 使用极轻单层有色微阴影（如 `primary.copy(alpha = 0.18f)`）；深色模式下进一步弱化或关闭阴影；长列表内小按钮不做阴影海拔动画。

### 7.5 防连点与无障碍

* 关键操作内置 `300ms ~ 500ms` 点击防抖节流，但视觉与触觉反馈 **0 延迟**响应；尊重系统震动开关与“减少动画”设置。

---

## 8. 标准化交互组件

### 8.1 类手机系统设置列表

* 原生 Android 系统设置风格分组列表：顶栏仅留短标题与返回图标；按维度分组包裹在大圆角浮岛色块内（对齐 **3.1**，组内严禁分割线与外描边，靠间距与对齐分隔）。
* 单行高度 `>= 56.dp`：左侧圆形/低饱和容器图标 → 中间极短标题与可选当前值 → 右侧箭头 / 开关 / 短标签。主题切换落位见 **3.3**。

### 8.2 页内弹出 / 收放式搜索框（不跳搜索页）

* **禁止**单独新建 `SearchScreen` 路由。收起态顶栏仅显示搜索图标；点击后原地平滑展开为浮岛色块圆角胶囊输入框（`AnimatedVisibility` / `AnimatedContent` 约 `200ms ~ 250ms`），自动聚焦并适配 `imePadding()`。
* 左侧返回/收起图标、有字时右侧显示清除图标，支持 `BackHandler` 收起；输入经 `debounce(200L)` + `distinctUntilChanged()` 后台实时过滤当前列表。

### 8.3 列表项三点溢出菜单（Overflow Dropdown Menu）

* 列表项右侧保留竖向三点图标按钮（`MoreVert`），点击就近向下/向左弹出（避让右/底边界），右上角锚点缩放淡入（`150ms ~ 200ms`），无标题无关闭按钮，点空白或返回收起。
* 容器 `RoundedCornerShape(18.dp)`、`widthIn(min = 160.dp, max = 220.dp)`、上下 `8.dp` / 左右 `6.dp`（使用 **3.1** 浮岛色块，无外描边、无多层弥散阴影）。
* 菜单项高 `44.dp ~ 48.dp`、左右 `14.dp`、反馈圆角 `10.dp`；左侧 `20.dp` 图标（遵循 **2**）+ `12.dp ~ 14.dp` 间距 + `14sp ~ 15sp` Medium 短动词；不可逆危险操作（如删除）固定置底，**不加分割线，改用额外顶部间距分隔**，低饱和警示红配极淡红按压态。

### 8.4 卡片角标与状态按钮（同色系毛玻璃自适应配色）

* 仅用于封面图 / 海报 / 专属主题色卡片（见 **3.1 例外**），**严禁写死纯白/纯灰**：
  * **浅色卡片**：提取主背景色降低亮度约 `10% ~ 16%` + 透明度 `0.45f ~ 0.65f` + 轻量背景模糊。
  * **深色卡片**：提取主背景色略微提亮（或叠加白色 `0.10f ~ 0.16f`）保持半透明磨砂。
  * **防糊红线**：同样严禁对角标自身容器 `blur()` 导致文字变糊；仅模糊其背后的局部卡片层或降级为同源半透明磨砂底色。
  * **文字与图标色**：直接继承卡片主标题前景色 `onCardTextColor`。
* 形状与排版：`CircleShape`、**无外描边、无阴影**，自然融在卡片背景上；左上角小标签（如 `6个月`）内边距 `5.dp / 12.dp`、`11sp ~ 12sp` SemiBold；右下角状态按钮（如 `🔒 已锁定`）视觉内边距 `8.dp / 16.dp`、左侧 `14.dp` 图标 + `6.dp` 间距 + `12sp ~ 13sp` Medium/SemiBold（若可点击，需满足 **2** 的 `48.dp` 热区）。
* **取色实现**：固定色卡片由模型携带 `accentSurfaceColor` / `onCardTextColor`；动态封面/图片卡片在后台线程（`Dispatchers.Default`）用 Android `Palette` API 提取并缓存结果。

---

## 9. 性能红线

* 使用 `collectAsStateWithLifecycle()`；UI State 使用不可变结构（`val` + `@Immutable` / `@Stable`）。
* 高频状态（滚动偏移、动画进度、按压缩放、模糊半径、搜索展开）延迟到绘制/布局阶段读取；善用 `derivedStateOf` / `remember` / 状态上提。
* `Lazy` 列表必须提供稳定 `key` 与 `contentType`；严禁主线程 I/O、耗时解析或同步取色（`Palette` 见 **8.4**）；图片加载做尺寸下采样与缓存，控制过度绘制。

---

## 10. 场景闭环与溢出 / 遮挡必检

* **场景完整性**：覆盖 `Loading`（骨架屏）、`Success`、`Empty`（图标 + 短动作）、`Error`（一键重试）；处理弱网/离线、权限拒绝及跳设置页、输入非法、防抖竞态、`SavedStateHandle` 旋转/重建及预测性返回。
* **完成后必检（窄屏、`fontScale = 1.3f`、横屏）**：
  * 系统栏 / 挖孔屏 / 导航手势条 / FAB / 软键盘均不得遮挡标题、搜索框、输入框、按钮及末条列表项（检查 `contentPadding` + Insets）。
  * 按钮文字、弹窗按钮行、三点菜单及展开态搜索框不得溢出屏幕、被裁切或相互重叠；弹窗无多余留白；阴影未被父容器裁切。

---

## 11. 免登录直入与个人页账号置顶

* 冷启动默认**不登录**直接进入主页与核心功能，严禁启动登录墙；所有本地与免账号功能开箱即用。
* 登录 / 注册 / 账号管理统一收拢在「个人页面」，**账号卡片固定置顶**（第一视觉区）：游客态显示默认头像 + 极短状态 + 登录按钮；已登录态显示头像 + 账号标识 + 快捷图标；下方紧接 **8.1** 设置分组入口。
* 仅在用户主动触发强依赖账号的操作（云同步、备份、发布）时弹出 **6** 极简毛玻璃登录引导，并保留「暂不」取消选项。全局 `AuthState`（`Guest` / `Authenticated`）驱动局部更新，不销毁主页导航栈，不堆砌营销红点。

---

## 12. AI 协作推进口令

1. **搭底座**：`按开发标准搭建基础层：ColorScheme（色块浮岛底层画布 + 高明度/灰蓝浮岛卡片色 + 低饱和按钮 + DataStore 三档主题 + SystemBarStyle，严禁 1px 描边/分割线/多层弥散阴影）、AppShapes、Adaptive Icon（含 monochrome）、bouncyClickable + Feedback 按钮组件、Glass 弹窗/面板、ItemOverflowMenu、CardAdaptiveBadge/StatusPill、ExpandableSearchBar、Settings 分组列表及 AuthState 游客骨架。`
2. **拆场景**：`暂不写代码，为「[模块名]」输出正常流、异常边界、UiState/UiEvent、沉浸滚动显隐及图标减字映射表。`
3. **写页面**：`按确认方案编写「[模块名]」ViewModel、有状态 Screen、无状态 Content 及浅/深色 @Preview，完成后自检溢出、遮挡与弹窗留白。`
4. **终审**：`以 Android 性能工程师视角审查上面代码，按第 13 节 Checklist 逐项排查问题并仅给出修复后的关键代码。`

---

## 13. 交付审查 Checklist

| 检查项 | 验收要点 | 通过 |
| :--- | :--- | :---: |
| 色块浮岛层级 | 零 `1px solid` 外描边、零分割线、零多层弥散阴影；靠冷暖浅灰底/高明度块或深灰蓝块分层 | \[ \] |
| 图标与热区 | 统一 Material Symbols Rounded 线框风格；减字清晰；带 `contentDescription`；可点热区 `>= 48.dp` | \[ \] |
| 主题与免登录 | 默认免登录直进主页；个人页账号置顶；三档主题放设置页且 DataStore 无闪烁持久化 | \[ \] |
| 圆角与桌面图标 | 统一走 `AppShapes` 与同心圆角；Adaptive Icon 在 `66dp` 安全区内含 `monochrome` 层 | \[ \] |
| 沉浸式与弹窗 | `enableEdgeToEdge()`；毛玻璃只模糊底层不模糊前景；紧贴内容、无标题无叉号、点空白关 | \[ \] |
| 反馈与按钮 | 默认 `wrapContentWidth()`；`bounded = true` 严格顺序；仅主按钮/FAB 留极轻单层微阴影 | \[ \] |
| 交互组件 | 类系统设置分组浮岛列表；页内展开收放搜索（不跳页）；三点菜单无分割线且危险项置底红字 | \[ \] |
| 卡片自适应角标 | 同源半透明磨砂底色 + 继承文字色；无外描边无阴影；`Palette` 后台异步缓存 | \[ \] |
| 性能与溢出遮挡 | `collectAsStateWithLifecycle`；延迟读取；Lazy `key`/`contentType`；四态完整；无溢出遮挡 | \[ \] |