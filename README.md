# 知历（ZhiLi）

安静、离线、无广告的安卓万年历日历：**万年历黄历 · 中国法定节假日与调休 · 十二时辰知识**。

设计参考开源项目 [ziwu-clock（知午）](https://github.com/xioceng/ziwu-clock) 的视觉与十二时辰表盘；农历 / 节气 / 干支 / 黄历计算使用 [lunar-java](https://github.com/6tail/lunar-java)（1.7.9，MIT）纯本地完成。

- 包名：`com.zhili.calendar`
- 版本：**1.2.0（versionCode 1）**，minSdk 26（Android 8.0），targetSdk / compileSdk 34
- 技术栈：Kotlin 1.9.22 · Jetpack Compose（BOM 2024.02.02，Material3）· AGP 8.2.1 / Gradle 8.2.1 · JDK 17
- 零广告、零联网：**不声明 `INTERNET` 权限**，不集成任何广告 / 统计 / 推送 SDK，没有账号与内购

## 功能版本

### V1.0（P0）基础版

| 模块 | 内容 |
| --- | --- |
| 日历页 | 月视图（6×7 网格，可切换周视图）、左右滑动切换、农历 / 节气 / 节日副标题、休 / 班角标、当前选中日摘要卡（农历、四柱干支、宜忌）、节气小卡、假日小卡、时辰条（当前时辰、进度条、下一时辰倒计时） |
| 日期详情抽屉 | 宜忌、值神（黄道 / 黑道）、十二建星、冲煞、星宿、胎神占方、纳音、彭祖百忌、节气交节时刻（上一 / 下一节气）、距离天数、添加到系统日程、生成日签 |
| 假日页 | 下一个法定假日倒计时、2026 / 2027 年切换、每个假期卡片（天数、起止、调休上班日、放假中状态）、24 节气时间轴（当前 / 下一）、数据来源脚注；点假期卡跳到日历 |
| 时辰页 | 12 等分圆盘（当前时辰高亮 + 进度弧、可点击扇区）、表盘中心时间与当令经络、下一时辰倒计时、十二时辰列表、时辰知识卡抽屉（简介、三条养护提示、宜 / 忌） |
| 外观 | 五套主题：自动 / 墨夜 / 青瓷 / 朱砂 / 素笺；「自动」按 9 个时刻节点在 8 组时段色板间做 smoothstep 插值（墨夜→破晓→晨曦→上午→正午→午后→黄昏→入夜→墨夜） |
| 长辈模式 | 整体字号（sp）放大 1.2 倍 |
| 离线数据包 | 2026、2027 年放假安排内置，全年份本地计算，无需联网 |

### V1.1（P1）增强版

- **桌面小组件 ×3**：今日 2×2（农历大字、干支、宜忌、当前时辰）、月历 4×5（整月数字 + 农历 / 节气 + 休班角标 + 今日高亮）、时辰表盘 2×2（十二时辰圆盘 + 时间 + 当令经络）；Canvas 本地渲染位图 + RemoteViews，点击直达对应 Tab，主题 / 显示开关变化后立即刷新
- **本地提醒**：调休上班（前一天 20:00 与当天 07:30）、节气（当天 09:00）、纪念日（当天 09:00）；AlarmManager 本地调度 + 通知渠道，开机 / 改时间 / 升级后自动重排，Android 13+ 动态申请通知权限
- **日签分享**：本地 Canvas 渲染 1080×1920 长图（主题随当前时间），FileProvider + 系统分享
- **周起始日切换**：周一（默认）/ 周日
- **日历显示开关**：显示农历、显示节气、显示休 / 班角标、表盘显示秒、经络养生提示（影响 App 与小组件）

### V1.2（P2）完整版

- **时辰表盘动态壁纸**：`WallpaperService` + `SurfaceHolder` 每秒重绘，圆盘高亮当前时辰与进度弧，下方显示日期、农历、干支、宜忌
- **节假日数据包**：在「我的 → 节假日数据包」通过系统文件选择器（SAF）导入 JSON，可新增后续年份或覆盖内置年份；支持导出与移除；解析时校验 schema、年份范围、日期合法性、起止先后、调休日期
- **农历生日与纪念日**：支持公历 / 农历（含闰月）每年重复；农历三十在小月自动顺延到廿九、闰月不存在时退回平月同日、公历 2 月 29 日在平年按 2 月 28 日；列表显示倒数天数，可单独开关提醒
- **时辰提示音**：跨入新时辰时轻响一声，**默认关闭**

### 明确不做

开屏 / 信息流广告、资讯 / 社区、账号云同步、会员内购、网络 / 定位 / 通讯录权限。

## 权限与隐私

APK 仅声明两项普通权限（可在 `aapt2 dump badging` 中核对）：

| 权限 | 用途 |
| --- | --- |
| `POST_NOTIFICATIONS` | 仅「本地提醒」弹出通知，开启提醒开关时才动态申请（Android 13+） |
| `RECEIVE_BOOT_COMPLETED` | 开机后重新安排已开启的本地提醒 |

- **没有 `INTERNET` 权限**：系统层面即无法联网。
- 添加到日程：使用系统日历的 `ACTION_INSERT` 新建日程界面，不申请日历读写权限。
- 导入 / 导出数据包：系统文件选择器（SAF）只授予所选文件的读取权，不申请存储权限。
- 分享日签 / 数据包：`FileProvider` 临时授权；设置、纪念日、导入的数据包只保存在本机应用私有目录。

## 工程结构

```
app/src/main/java/com/zhili/calendar/
├── MainActivity.kt              单 Activity（edge-to-edge），接收小组件 / 通知的 tab 参数
├── core/                        纯 Kotlin 领域层（可独立做 JVM 单测）
│   ├── Dates.kt                 日期键、周几、月 / 周网格（周一或周日开头）
│   ├── Lunar.kt                 LunarEngine：DayInfo 黄历信息、24 节气（含交节时刻）、节气区间
│   ├── Holidays.kt              2026 / 2027 放假安排、休班 marks、下一个假期、数据包 JSON 编解码
│   ├── Shichen.kt               十二时辰数据、indexOf、已过 / 剩余秒、倒计时格式化
│   ├── Palette.kt               11 组色板、自动主题 9 节点插值
│   └── Anniversaries.kt         农历 / 公历纪念日下一次日期（夹取与闰月回退）
├── data/AppPrefs.kt             SharedPreferences：主题、长辈模式、周起始、显示开关、提醒、数据包、纪念日
├── ui/                          Compose 界面
│   ├── App.kt                   AppState、根布局、底部 Tab、Toast、字体缩放
│   ├── Theme.kt                 Palette → ZhColors
│   ├── Widgets.kt               卡片、胶囊、开关、分段控件、设置行、Tab 图标（Canvas 自绘）
│   ├── CalendarScreen.kt        日历页（月 / 周视图、时辰条、摘要卡、小卡）
│   ├── DayDetail.kt             日期详情抽屉 + 添加到系统日程
│   ├── ShichenScreen.kt         时辰圆盘（Canvas + TextMeasurer）、列表、知识卡抽屉
│   ├── HolidayScreen.kt         假日页
│   └── MineScreen.kt            我的页、纪念日子页 / 编辑器、数据包页、隐私页、关于页
├── gfx/Gfx.kt                   android.graphics 公共绘制（文字 / 圆角 / 胶囊 / 圆盘）
├── widget/                      三款 AppWidget（BaseWidgetProvider + WidgetUpdater）与 WidgetRenderer
├── wallpaper/ShichenWallpaperService.kt   时辰表盘动态壁纸
├── share/PosterRenderer.kt      日签长图渲染与系统分享
└── remind/Reminders.kt          提醒计划、AlarmManager 调度、通知、开机重排；Chime.kt 提示音

app/src/test/java/com/zhili/calendar/
├── core/*Test.kt                49 个纯 JVM 测试（历法 / 时辰 / 节假日 / 色板 / 纪念日 / 日期网格）
└── AndroidLayerTest.kt          Robolectric 测试（偏好持久化、数据包导入、提醒计划、日签与小组件渲染）
```

## 构建与测试

环境：JDK 17、Android SDK（platform android-34、build-tools 34.0.0）。`local.properties` 需指向本机 SDK，已被 `.gitignore` 忽略。

```bash
# 运行全部 JVM 测试（含 Robolectric，需要联网下载测试依赖）
./gradlew :app:testDebugUnitTest

# 构建 APK
./gradlew :app:assembleRelease   # 输出 app/build/outputs/apk/release/app-release.apk
./gradlew :app:assembleDebug
```

**Windows 中文路径提示**：工程位于含中文的目录时，`gradle.properties` 已设置 `android.overridePathCheck=true` 才能通过 AGP 校验；另外 Gradle 8.2.1 在中文路径下运行 `testDebugUnitTest` 会出现测试类 `ClassNotFoundException`，此时可给工程目录建一个纯 ASCII 的目录联接（`mklink /J C:\zhili-asc D:\文档\github\calander-zhi`），在联接路径下执行测试即可。

### 签名说明

`release` 构建类型当前复用 debug 签名（`signingConfig = signingConfigs.getByName("debug")`），以便直接安装体验；**正式发布请替换为你自己的 keystore**，不要使用本仓库的 debug 签名对外分发。

## 历法口径

- 年柱、生肖：按**立春当日**切换（`getYearInGanZhiByLiChun` / `getYearShengXiaoByLiChun`）
- 月柱：按节气（节）**当日**切换（`getMonthInGanZhi`）
- 日柱：00:00 换日（`getDayInGanZhi`）
- 节气交节时刻：lunar-java 计算的北京时间（UTC+8）
- 日期格副标题优先级：节日 > 节气 > 农历初一显示月名（如「冬月」）> 农历日
- 节日名做简称映射：元旦节→元旦、国庆节→国庆、龙头节→龙抬头、圣诞节→圣诞 等

## 数据来源与免责声明

- 放假安排：2026 年《国务院办公厅关于 2026 年部分节假日安排的通知》（国办发明电〔2025〕7 号，2025-11-04 发布）；2027 年（国办发明电〔2026〕10 号，2026-11-05 发布）。后续年份以国务院办公厅正式通知为准，通过数据包导入。
- 黄历宜忌、值神、胎神、彭祖百忌等属传统民俗文化展示，仅供参考。
- 十二时辰经络与养生提示沿用参考项目 ziwu-clock 的内容，属传统中医养生文化展示，**不构成医疗建议**。
- 第三方组件：lunar-java 1.7.9（6tail，MIT License），纯本地计算库，无网络与广告代码。

## 已知限制

- 桌面小组件按系统 `updatePeriodMillis`（30 分钟）刷新，打开应用或修改设置时立即刷新；表盘小组件的秒数 / 时辰在两次刷新之间可能滞后。
- 「自动」主题跟随本机时钟，每分钟重算一次配色，跨过时段节点时颜色渐变过渡。
- 本地提醒使用非精确闹钟（`setAndAllowWhileIdle`），在系统省电策略下可能有数分钟延迟。
- 动态壁纸仅在可见时每秒重绘，息屏 / 被遮挡时停止。