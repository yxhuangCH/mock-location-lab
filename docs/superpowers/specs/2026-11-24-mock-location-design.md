# Mock Location Lab — 设计文档

- **日期**:2026-11-24
- **状态**:待用户审阅
- **背景**:基于对「考勤定位神器」(`com.lizhang.rui` v1.0.8)的逆向分析(见 `~/ai_project/kaoqin-analysis/IMPLEMENTATION.md`),独立实现一个用于技术学习的 Android 虚拟定位应用,验证 Android 官方模拟位置(Mock Location)机制的完整链路。

## 1. 目标与非目标

### 目标(第一版 = 最小核心版)

1. 通过 Android 官方 `LocationManager` 测试提供器(Test Provider)机制,向全系统注入用户选定的经纬度。
2. osmdroid(OpenStreetMap)地图点选目标坐标,同时支持手动输入/粘贴坐标。
3. 前台服务(`foregroundServiceType=location`)持续注入,杀进程后可恢复。
4. 悬浮窗状态指示(可拖动),通知栏常驻通知。
5. JVM 单元测试覆盖纯逻辑;真机手动验收注入链路。

### 非目标(范围护栏,明确不做)

- **反检测 / 规避其他 App 的 mock 检测**(原 app 的 Xposed hook 层)——绕过第三方应用完整性检测不属于本项目范围。
- 轨迹模拟、历史收藏(划入后续版本候选)。
- 水印相机、会员/充值、云打卡、开机自启、代码加固。

## 2. 需求摘要(已与用户确认)

| 决策点 | 结论 |
|---|---|
| 功能范围 | 最小核心版:注入服务 + 选点 UI + 前台保活 + 悬浮窗 |
| 选点方式 | osmdroid 地图选点(免 key、开源)+ 手动输入/粘贴 |
| 技术栈 | Kotlin + Jetpack Compose(osmdroid 经 `AndroidView` 嵌入) |
| 架构 | 方案 A:单 app 模块,服务持有注入器,UI 经 Intent/StateFlow 通信 |
| 测试 | JVM 单测(纯逻辑)+ 华为真机(Android 15, API 35)手动验收 |

## 3. 技术环境

- 项目目录:`~/ai_project/mock-location-lab`,包名 `lab.mocklocation`
- minSdk 26 / targetSdk 35 / compileSdk 36
- Kotlin 2.x,Compose BOM;Gradle Wrapper(首次构建用 Homebrew gradle 生成)
- 依赖:osmdroid(`org.osmdroid:osmdroid-android`)、Compose、Lifecycle、Kotlinx Coroutines、JUnit5(单测)
- 验收设备:华为 BLK-AL80,Android 15 (API 35),无 GMS——**验收地图用高德/百度 App,不用 Google 系**

## 4. 架构与组件

```
┌─────────────────────────────────────────────┐
│ MainActivity (Compose, 单 Activity)          │
│  ├─ MapScreen         osmdroid 地图点选坐标   │
│  ├─ ControlPanel      坐标显示 + 启动/停止    │
│  └─ OnboardingScreen  权限与开发者选项引导    │
└──────┬──────────────────────▲───────────────┘
   Intent 命令              StateFlow 状态
 (START/STOP/UPDATE)   (InjectionStateStore)
       ▼                  │
┌─────────────────────────────────────────────┐
│ MockLocationService (前台服务, type=location) │
│  ├─ LocationInjector   封装 LocationManager  │
│  │     addTestProvider(gps / network)        │
│  │     setTestProviderLocation 循环写入       │
│  ├─ InjectionLoop      协程, 每 1s 重注入     │
│  └─ OverlayController  悬浮状态指示(可拖动)   │
└─────────────────────────────────────────────┘
```

### 组件职责

| 组件 | 职责 | 关键依赖 |
|---|---|---|
| `MockLocationService` | 前台服务宿主;接收命令 Intent;驱动注入协程;管理通知与悬浮窗 | LocationInjector, InjectionStateStore |
| `LocationInjector` | 封装 `LocationManager` 测试提供器全生命周期:注册 → 启用 → 写坐标 → 移除 | `LocationManager` |
| `InjectionLoop` | 服务内协程,每 1s 用当前目标坐标重写一次(部分设备需要持续刷新) | kotlinx-coroutines |
| `InjectionStateStore` | StateFlow 单例,服务写入、UI/悬浮窗订阅;状态见 §5 | 无(纯 Kotlin) |
| `Coordinates` | 经纬度解析与校验(十进制、含空格/全角字符、从粘贴文本提取) | 无(纯 Kotlin) |
| `OverlayController` | WindowManager 添加可拖动悬浮指示 view | `SYSTEM_ALERT_WINDOW` 权限 |
| `MockLocationChecker` | 检查本 App 是否被选为模拟位置应用(AppOpsManager);引导跳转开发者设置 | `AppOpsManager` |

### 数据流

1. 地图点选/手动输入 → `Coordinates` 校验 → 写入 `SharedPreferences` + 发送 `UPDATE` 命令 Intent。
2. `START` 命令 → 服务启动前台通知 → `LocationInjector` 注册测试提供器 → `InjectionLoop` 开始循环写入。
3. 每次写入结果与各 provider 健康度 → `InjectionStateStore` → UI 与悬浮窗刷新。
4. `STOP` 命令 → 停止协程 → 移除测试提供器 → 服务关闭前台。

### 关键设计决策

1. **UI 与服务解耦走 Intent + StateFlow 单例,不用 Binder**:服务可独立存活,Activity 重建不丢状态(与原 app `ServiceGo` 模式一致)。
2. **注入 provider 策略**:尝试 `gps` + `network` 两个测试提供器,分别上报成功/失败;华为设备的 fused provider 不可注入属预期,不作为失败。
3. **纯逻辑零 Android 依赖**(`Coordinates`、状态机):保证 JVM 单测可覆盖,不依赖 Robolectric。
4. **坐标持久化**:SharedPreferences 保存最后注入点;`START_STICKY` 服务重启后自动恢复注入。**不做** `RECEIVE_BOOT_COMPLETED` 开机自启。

## 5. 状态机

```
        START            注入成功
 IDLE ───────► STARTING ───────► INJECTING
  ▲               │                 │  ▲
  │               │ SecurityException│  │ UPDATE(改坐标,保持注入)
  │               ▼                 ▼  │
  │           ERROR(NEED_MOCK_APP)  ERROR(PROVIDER_FAILED)
  │               │                 │
  └────── STOP ◄──┴─────────────────┘
```

- 附加错误态:`LOCATION_OFF`(系统定位总开关被关,监听 `LocationManager.MODE_CHANGED`)。
- 非法迁移(如 IDLE 收到 UPDATE)被状态机拒绝并记录,不崩溃。
- provider 粒度状态:`gps` / `network` 各自独立为 健康 / 不可用,只要 `gps` 健康整体即视为 `INJECTING`。

## 6. 错误处理与边界情况

| 场景 | 行为 |
|---|---|
| 未把本 App 设为"模拟位置信息应用" | `addTestProvider` 抛 `SecurityException` → `ERROR(NEED_MOCK_APP)`;Onboarding 图文引导 + 一键跳 `Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS` |
| 单 provider 注入失败(如 network 被禁) | 不整体失败;状态里按 provider 展示健康/不可用 |
| 系统定位开关被关 | 状态变 `ERROR(LOCATION_OFF)` 并提示 |
| 悬浮窗权限未授予 | 只影响悬浮指示,不阻塞注入;ControlPanel 提供跳权限页入口 |
| 服务被系统回收 | `START_STICKY` + 前台通知;重启后从 SharedPreferences 恢复上次坐标继续注入 |
| 第三方地图看不到位置跳变 | ControlPanel 展示已注入坐标、各 provider 状态、最近写入时间,供自助排查 |
| 坐标非法(超 ±90/±180、格式错误) | `Coordinates` 解析层拒绝并提示,不进入注入流程 |

## 7. 权限声明(manifest)

```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_MOCK_LOCATION" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION" />
<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
<uses-permission android:name="android.permission.INTERNET" />           <!-- osmdroid 瓦片 -->
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

服务声明:`android:foregroundServiceType="location"`,非 exported。

## 8. 测试

### JVM 单元测试(JUnit5 + 纯 Kotlin,不碰 Android 框架)

- `CoordinatesTest`:解析各种格式(十进制、含空格/全角字符、从剪贴板文本提取);边界 ±90/±180;非法输入拒绝。
- `InjectionStateMachineTest`:状态迁移 IDLE → STARTING → INJECTING →(STOP)→ IDLE,以及进入各 ERROR 态后 STOP 回到 IDLE;非法迁移被拒绝(用 fake injector 驱动)。
- `CommandCodecTest`:Intent extra 编解码往返一致(命令、坐标、错误码)。

### 真机手动验收清单(写入 README,逐项打勾)

1. 开发者选项 → 模拟位置信息应用 → 选本 App。
2. App 内地图选点(例:北京天安门)→ 点"开始模拟"。
3. 打开高德地图 → 定位点跳到目标坐标。
4. 拖动悬浮窗、状态指示正常;通知栏有前台服务通知。
5. 点"停止"→ 高德地图恢复真实位置。
6. 注入中杀掉 App 进程 → 重进 App,状态与坐标恢复。

## 9. 里程碑(对应实现计划)

1. 构建脚手架:Gradle Wrapper、依赖、空 Compose 壳,真机可安装运行。
2. 纯逻辑层 + 单测:`Coordinates`、状态机、命令编解码。
3. `LocationInjector` + `MockLocationService` + 通知:命令行式临时入口可启动注入。
4. Compose UI:Onboarding、MapScreen(osmdroid)、ControlPanel。
5. 悬浮窗 + 状态展示 + 持久化恢复。
6. 真机验收清单全过,README 完成。
