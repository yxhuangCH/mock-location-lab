# Mock Location Lab

用于技术学习的 Android 虚拟定位(Mock Location)实验项目:osmdroid 地图选点,
前台服务经 `LocationManager` 测试提供器向全系统持续注入坐标。
仅使用 Android 官方开发者机制,不含任何针对第三方 App 的反检测逻辑。

## 构建

```bash
# 若网络需代理才能下载依赖,先设置(仅首次下载 Gradle Wrapper 时需要,按需替换地址):
# export JAVA_TOOL_OPTIONS="-Dhttp.proxyHost=<host> -Dhttp.proxyPort=<port> -Dhttps.proxyHost=<host> -Dhttps.proxyPort=<port>"
./gradlew installDebug   # 需连接设备
```

需要:JDK 17,Android SDK(api-35),`local.properties` 指向 SDK 路径。

## 使用

1. 系统开发者选项 → 「选择模拟位置信息应用」→ 选 Mock Location Lab。
2. App 内授予定位/通知权限;如需悬浮状态指示,点「开启悬浮窗权限」。
3. 地图点选或输入经纬度,点「开始模拟」。
4. 用高德/百度地图验证(部分地图 App 可能不生效)。
5. 「停止模拟」恢复真实定位。

## 使用引导教程

首次安装启动后,App 会显示三步引导(可跳过,但跳过后仍需完成必要设置才能进入主界面)。
以下是完整的手动步骤,截图来自 Android 17 中文界面。

### 第 1 步:开启开发者选项

进入「设置 → 关于手机」,连续点击「版本号」7 次,按提示输入锁屏密码。

<img src="app/src/main/res/drawable-nodpi/first_run_step1_about_phone.webp" width="220" alt="关于手机页面,版本号位置示意">

### 第 2 步:找到开发者选项

返回「设置 → 系统」,点开「开发者选项」,找到「选择模拟位置信息应用」。

<img src="app/src/main/res/drawable-nodpi/first_run_step2_developer_options.webp" width="220" alt="开发者选项列表,含选择模拟位置信息应用">

### 第 3 步:选择 Mock Location Lab

点「选择模拟位置信息应用」,在弹窗中选择 Mock Location Lab。

<img src="app/src/main/res/drawable-nodpi/first_run_step3_mock_app_dialog.webp" width="220" alt="选择模拟位置信息应用弹窗,已选中 Mock Location Lab">

完成后回到 App 授予定位权限,在地图点选或输入「纬度, 经度」,点「开始模拟」即可。

## 架构

- `core/`:零 Android 依赖纯逻辑 —— `Coordinates`(解析校验)、
  `InjectionStateMachine`(状态机+副作用)、`CommandCodec`、`InjectionStateStore`(StateFlow 总线)。
- `inject/`:`LocationInjector`(测试提供器封装)、`MockLocationService`(前台服务)、
  `NotificationHelper`(前台通知)、`TargetStore`(SharedPreferences 持久化)、`ServiceIntents`(Intent 桥)。
- `check/`:`MockLocationChecker`(是否已选为模拟位置应用)、`PermissionChecks`(权限检查)。
- `overlay/`:悬浮状态指示。
- `ui/`:Compose —— Theme / Onboarding / Map(osmdroid)/ ControlPanel / MainViewModel。

UI 与服务经 Intent 命令 + StateFlow 解耦;`START_STICKY` + 持久化坐标支持进程恢复。

## 测试

```bash
./gradlew testDebugUnitTest   # JVM 单测:坐标解析、状态机、命令编解码、状态总线
```

真机手动验收清单见 spec `docs/superpowers/specs/2026-11-24-mock-location-design.md` §8。

## 已知限制

- MAPNIK 瓦片在大陆网络加载慢;空白网格不影响选点。
- 国产 ROM 可能拦截 START_STICKY 自动重启;此时重进 App 一键恢复(坐标已持久化)。
- 注入位置带系统 mock 标记(`Location.isMock` 为 true),检测严格的目标 App 会识别——本项目不规避。

