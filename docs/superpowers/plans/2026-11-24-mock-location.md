# Mock Location Lab 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 构建一个用于技术学习的 Android 虚拟定位 App:osmdroid 地图选点,前台服务经 `LocationManager` 测试提供器向全系统持续注入假坐标。

**Architecture:** 单 app 模块。`MockLocationService`(前台服务,type=location)持有 `LocationInjector`(测试提供器封装),由纯 Kotlin 状态机驱动;Compose UI 经 Intent 发命令、经 `InjectionStateStore`(StateFlow 单例)收状态。纯逻辑(坐标解析、状态机、命令编解码)零 Android 依赖,JVM 单测覆盖。

**Tech Stack:** Kotlin 2.0.21, AGP 8.7.3, Gradle 8.11.1, Jetpack Compose (BOM 2024.12.01), osmdroid 6.1.20, kotlinx-coroutines 1.9.0, JUnit 4.13.2。

**Spec:** `docs/superpowers/specs/2026-11-24-mock-location-design.md`(已批准)

**与 spec 的工程偏差(已确认无害,记录在案):**
1. `compileSdk 35`(spec 写 36):AGP 8.7.3 稳定支持到 35,且本机已装 android-35 platform;真机也是 API 35。
2. 单测用 **JUnit 4**(spec 写 JUnit 5):Android 模块 JVM 单测零配置;纯逻辑测试不需要 JUnit 5 特性。
3. manifest 增加 `POST_NOTIFICATIONS`(spec 漏列):Android 13+ 前台服务通知需要运行时权限。

**构建环境要点(macOS, 中国大陆网络):**
- JDK 17(Temurin)已装;Android SDK 在 `~/Library/Android/sdk`(platforms: android-35)。
- 本机代理 `127.0.0.1:7890`。Gradle 依赖下载走 `gradle.properties` 的 `systemProp`;**Gradle Wrapper 发行包下载不认 gradle.properties**,首次执行 `./gradlew` 前必须 `export JAVA_TOOL_OPTIONS="-Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=7890 -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7890"`。
- 验收设备:华为 BLK-AL80(Android 15),已开 USB 调试,`adb devices` 可见。

---

### Task 1: 项目脚手架

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `local.properties`
- Create: `app/build.gradle.kts`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/kotlin/lab/mocklocation/MainActivity.kt`(临时占位,Task 9 替换)

- [ ] **Step 1: 写根构建文件**

`settings.gradle.kts`:
```kotlin
pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "mock-location-lab"
include(":app")
```

`build.gradle.kts`:
```kotlin
plugins {
    id("com.android.application") version "8.7.3" apply false
    kotlin("android") version "2.0.21" apply false
    kotlin("plugin.compose") version "2.0.21" apply false
}
```

`gradle.properties`:
```properties
org.gradle.jvmargs=-Xmx2g
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
systemProp.http.proxyHost=127.0.0.1
systemProp.http.proxyPort=7890
systemProp.https.proxyHost=127.0.0.1
systemProp.https.proxyPort=7890
```

`local.properties`:
```properties
sdk.dir=/Users/yxhuang/Library/Android/sdk
```

- [ ] **Step 2: 写 app 模块构建文件与 manifest**

`app/build.gradle.kts`:
```kotlin
plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
}

android {
    namespace = "lab.mocklocation"
    compileSdk = 35

    defaultConfig {
        applicationId = "lab.mocklocation"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
```

`app/src/main/AndroidManifest.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_MOCK_LOCATION" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <application
        android:label="Mock Location Lab"
        android:icon="@android:drawable/ic_menu_mylocation"
        android:theme="@android:style/Theme.Material.NoActionBar">

        <activity android:name=".MainActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <service
            android:name=".inject.MockLocationService"
            android:exported="false"
            android:foregroundServiceType="location" />
    </application>
</manifest>
```

临时占位 `app/src/main/kotlin/lab/mocklocation/MainActivity.kt`:
```kotlin
package lab.mocklocation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Text("Mock Location Lab scaffold OK") }
    }
}
```

- [ ] **Step 3: 生成 Gradle Wrapper**

本机没有 gradle 命令,先用 Homebrew 装(仅用于生成 wrapper,之后构建都走 `./gradlew`):

```bash
cd /Users/yxhuang/ai_project/mock-location-lab
https_proxy=http://127.0.0.1:7890 brew install gradle
gradle wrapper --gradle-version 8.11.1 --distribution-type bin
```
Expected: 生成 `gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.properties`。

- [ ] **Step 4: 首次构建(走代理下载发行包与依赖)**

```bash
cd /Users/yxhuang/ai_project/mock-location-lab
export JAVA_TOOL_OPTIONS="-Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=7890 -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7890"
./gradlew assembleDebug
```
Expected: `BUILD SUCCESSFUL`。后续所有 gradle 命令都在此环境变量下执行。

- [ ] **Step 5: 真机安装验证**

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n lab.mocklocation/.MainActivity
```
Expected: 设备上 App 打开,显示 "Mock Location Lab scaffold OK"。

- [ ] **Step 6: Commit**

```bash
cd /Users/yxhuang/ai_project/mock-location-lab
git add -A
git commit -m "chore: gradle/AGP scaffold with compose and osmdroid deps"
```

---

### Task 2: Coordinates 坐标解析(TDD)

**Files:**
- Test: `app/src/test/kotlin/lab/mocklocation/core/CoordinatesTest.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/core/Coordinates.kt`

- [ ] **Step 1: 写失败测试**

`app/src/test/kotlin/lab/mocklocation/core/CoordinatesTest.kt`:
```kotlin
package lab.mocklocation.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoordinatesTest {

    @Test fun `parse 标准十进制`() {
        assertEquals(Coordinates(39.9087, 116.3975), Coordinates.parse("39.9087, 116.3975"))
    }

    @Test fun `parse 支持全角逗号与空白分隔`() {
        assertEquals(Coordinates(39.9087, 116.3975), Coordinates.parse("39.9087，116.3975"))
        assertEquals(Coordinates(39.9087, 116.3975), Coordinates.parse("39.9087 116.3975"))
        assertEquals(Coordinates(39.9087, 116.3975), Coordinates.parse("39.9087；116.3975"))
    }

    @Test fun `parse 纬度超界拒绝`() {
        assertNull(Coordinates.parse("91.0, 116.0"))
        assertNull(Coordinates.parse("-90.1, 116.0"))
    }

    @Test fun `parse 经度超界拒绝`() {
        assertNull(Coordinates.parse("39.0, 181.0"))
        assertNull(Coordinates.parse("39.0, -180.1"))
    }

    @Test fun `parse 边界值通过`() {
        assertEquals(Coordinates(90.0, 180.0), Coordinates.parse("90, 180"))
        assertEquals(Coordinates(-90.0, -180.0), Coordinates.parse("-90, -180"))
    }

    @Test fun `parse 非数字与分量数不符拒绝`() {
        assertNull(Coordinates.parse("abc"))
        assertNull(Coordinates.parse("39.9"))
        assertNull(Coordinates.parse("39.9, 116.4, 10"))
        assertNull(Coordinates.parse(""))
    }

    @Test fun `extract 从杂乱文本提取第一对坐标`() {
        assertEquals(
            Coordinates(39.908722, 116.397499),
            Coordinates.extract("天安门: 39.908722, 116.397499 附近"),
        )
    }

    @Test fun `extract 无坐标返回 null`() {
        assertNull(Coordinates.extract("没有坐标"))
    }

    @Test fun `toString 输出六位小数`() {
        assertEquals("39.908722, 116.397499", Coordinates(39.908722, 116.397499).toString())
    }
}
```

- [ ] **Step 2: 运行确认失败**

```bash
./gradlew :app:testDebugUnitTest --tests "lab.mocklocation.core.CoordinatesTest"
```
Expected: 编译失败 `Unresolved reference: Coordinates`(测试先行,实现不存在)。

- [ ] **Step 3: 实现 Coordinates**

`app/src/main/kotlin/lab/mocklocation/core/Coordinates.kt`:
```kotlin
package lab.mocklocation.core

/** 经纬度值对象。lat ∈ [-90, 90],lng ∈ [-180, 180]。 */
data class Coordinates(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "latitude out of range: $latitude" }
        require(longitude in -180.0..180.0) { "longitude out of range: $longitude" }
    }

    override fun toString(): String = "%.6f, %.6f".format(latitude, longitude)

    companion object {
        private val SEPARATORS = charArrayOf(',', ' ', '　', ';', '；')
        private val PAIR = Regex("(-?\\d{1,2}(?:\\.\\d+)?)[\\s,，]+(-?\\d{1,3}(?:\\.\\d+)?)")

        /** 解析恰好两个分量的文本为 "lat, lng";非法返回 null。 */
        fun parse(text: String): Coordinates? {
            val tokens = text.trim()
                .replace('，', ',')
                .split(*SEPARATORS)
                .filter { it.isNotBlank() }
            if (tokens.size != 2) return null
            val lat = tokens[0].toDoubleOrNull() ?: return null
            val lng = tokens[1].toDoubleOrNull() ?: return null
            return runCatching { Coordinates(lat, lng) }.getOrNull()
        }

        /** 从任意文本(如剪贴板)提取第一对合法坐标。 */
        fun extract(text: String): Coordinates? {
            val match = PAIR.find(text) ?: return null
            val lat = match.groupValues[1].toDoubleOrNull() ?: return null
            val lng = match.groupValues[2].toDoubleOrNull() ?: return null
            return runCatching { Coordinates(lat, lng) }.getOrNull()
        }
    }
}
```

- [ ] **Step 4: 运行确认通过**

```bash
./gradlew :app:testDebugUnitTest --tests "lab.mocklocation.core.CoordinatesTest"
```
Expected: `BUILD SUCCESSFUL`,9 个测试全过。

- [ ] **Step 5: Commit**

```bash
git add app/src/main/kotlin/lab/mocklocation/core/Coordinates.kt app/src/test/kotlin/lab/mocklocation/core/CoordinatesTest.kt
git commit -m "feat(core): Coordinates parse/extract with validation"
```

---

### Task 3: InjectionStateMachine 注入状态机(TDD)

**Files:**
- Test: `app/src/test/kotlin/lab/mocklocation/core/InjectionStateMachineTest.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/core/InjectionState.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/core/InjectionStateMachine.kt`

- [ ] **Step 1: 写失败测试**

`app/src/test/kotlin/lab/mocklocation/core/InjectionStateMachineTest.kt`:
```kotlin
package lab.mocklocation.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InjectionStateMachineTest {

    private val machine = InjectionStateMachine()
    private val target = Coordinates(39.9, 116.4)
    private val healthy = mapOf("gps" to ProviderHealth.HEALTHY)

    @Test fun `idle 收到 start 进入 starting 并注册 provider`() {
        val (state, effects) = machine.reduce(InjectionState.Idle, InjectionEvent.Start)
        assertEquals(InjectionState.Starting, state)
        assertEquals(listOf(Effect.RegisterProviders), effects)
    }

    @Test fun `starting 成功进入 injecting 并启动循环`() {
        val (state, effects) = machine.reduce(
            InjectionState.Starting, InjectionEvent.StartSucceeded(healthy, target),
        )
        assertTrue(state is InjectionState.Injecting)
        assertEquals(target, (state as InjectionState.Injecting).target)
        assertEquals(listOf(Effect.StartLoop), effects)
    }

    @Test fun `starting 失败进入 error 并注销 provider`() {
        val (state, effects) = machine.reduce(
            InjectionState.Starting,
            InjectionEvent.StartFailed(InjectionState.Reason.NEED_MOCK_APP),
        )
        assertEquals(InjectionState.Error(InjectionState.Reason.NEED_MOCK_APP), state)
        assertEquals(listOf(Effect.UnregisterProviders), effects)
    }

    @Test fun `injecting 收到 update 更换目标并保持注入`() {
        val injecting = InjectionState.Injecting(target, healthy, null)
        val newTarget = Coordinates(31.2, 121.5)
        val (state, effects) = machine.reduce(injecting, InjectionEvent.Update(newTarget))
        assertEquals(newTarget, (state as InjectionState.Injecting).target)
        assertEquals(listOf(Effect.Retarget(newTarget)), effects)
    }

    @Test fun `injecting 收到 write tick 只更新时间戳无副作用`() {
        val injecting = InjectionState.Injecting(target, healthy, null)
        val (state, effects) = machine.reduce(injecting, InjectionEvent.WriteTick(123L))
        assertEquals(123L, (state as InjectionState.Injecting).lastWriteEpochMs)
        assertTrue(effects.isEmpty())
    }

    @Test fun `injecting 收到 stop 回到 idle 并停止循环注销 provider`() {
        val injecting = InjectionState.Injecting(target, healthy, null)
        val (state, effects) = machine.reduce(injecting, InjectionEvent.Stop)
        assertEquals(InjectionState.Idle, state)
        assertEquals(listOf(Effect.StopLoop, Effect.UnregisterProviders), effects)
    }

    @Test fun `error 收到 stop 回到 idle`() {
        val (state, effects) = machine.reduce(
            InjectionState.Error(InjectionState.Reason.NEED_MOCK_APP), InjectionEvent.Stop,
        )
        assertEquals(InjectionState.Idle, state)
        assertEquals(listOf(Effect.StopLoop, Effect.UnregisterProviders), effects)
    }

    @Test fun `injecting 收到定位关闭进入 error 并停止循环注销`() {
        val injecting = InjectionState.Injecting(target, healthy, null)
        val (state, effects) = machine.reduce(injecting, InjectionEvent.LocationTurnedOff)
        assertEquals(InjectionState.Error(InjectionState.Reason.LOCATION_OFF), state)
        assertEquals(listOf(Effect.StopLoop, Effect.UnregisterProviders), effects)
    }

    @Test fun `非法迁移被拒绝且状态与副作用为空`() {
        val (state, effects) = machine.reduce(InjectionState.Idle, InjectionEvent.Update(target))
        assertEquals(InjectionState.Idle, state)
        assertTrue(effects.isEmpty())
    }
}
```

- [ ] **Step 2: 运行确认失败**

```bash
./gradlew :app:testDebugUnitTest --tests "lab.mocklocation.core.InjectionStateMachineTest"
```
Expected: 编译失败(类不存在)。

- [ ] **Step 3: 实现状态与状态机**

`app/src/main/kotlin/lab/mocklocation/core/InjectionState.kt`:
```kotlin
package lab.mocklocation.core

enum class ProviderHealth { HEALTHY, UNAVAILABLE }

/** 注入状态。providers 键为 LocationManager provider 名("gps"/"network")。 */
sealed interface InjectionState {
    data object Idle : InjectionState
    data object Starting : InjectionState
    data class Injecting(
        val target: Coordinates,
        val providers: Map<String, ProviderHealth>,
        val lastWriteEpochMs: Long?,
    ) : InjectionState
    data class Error(val reason: Reason) : InjectionState

    enum class Reason { NEED_MOCK_APP, PROVIDER_FAILED, LOCATION_OFF }
}

sealed interface InjectionEvent {
    data object Start : InjectionEvent
    data class StartSucceeded(
        val providers: Map<String, ProviderHealth>,
        val target: Coordinates,
    ) : InjectionEvent
    data class StartFailed(val reason: InjectionState.Reason) : InjectionEvent
    data class Update(val target: Coordinates) : InjectionEvent
    data class WriteTick(val epochMs: Long) : InjectionEvent
    data object Stop : InjectionEvent
    data object LocationTurnedOff : InjectionEvent
}

sealed interface Effect {
    data object RegisterProviders : Effect
    data object UnregisterProviders : Effect
    data object StartLoop : Effect
    data object StopLoop : Effect
    data class Retarget(val target: Coordinates) : Effect
}
```

`app/src/main/kotlin/lab/mocklocation/core/InjectionStateMachine.kt`:
```kotlin
package lab.mocklocation.core

/** 纯函数状态机:reduce 只返回 (新状态, 副作用清单),不执行任何 Android 操作。 */
class InjectionStateMachine {

    fun reduce(state: InjectionState, event: InjectionEvent): Pair<InjectionState, List<Effect>> = when {
        state is InjectionState.Idle && event is InjectionEvent.Start ->
            InjectionState.Starting to listOf(Effect.RegisterProviders)

        state is InjectionState.Starting && event is InjectionEvent.StartSucceeded ->
            InjectionState.Injecting(event.target, event.providers, null) to listOf(Effect.StartLoop)

        state is InjectionState.Starting && event is InjectionEvent.StartFailed ->
            InjectionState.Error(event.reason) to listOf(Effect.UnregisterProviders)

        state is InjectionState.Injecting && event is InjectionEvent.Update ->
            state.copy(target = event.target) to listOf(Effect.Retarget(event.target))

        state is InjectionState.Injecting && event is InjectionEvent.WriteTick ->
            state.copy(lastWriteEpochMs = event.epochMs) to emptyList()

        state is InjectionState.Injecting && event is InjectionEvent.LocationTurnedOff ->
            InjectionState.Error(InjectionState.Reason.LOCATION_OFF) to
                listOf(Effect.StopLoop, Effect.UnregisterProviders)

        event is InjectionEvent.Stop && state !is InjectionState.Idle ->
            InjectionState.Idle to listOf(Effect.StopLoop, Effect.UnregisterProviders)

        else -> state to emptyList() // 非法迁移:拒绝,不变
    }
}
```

- [ ] **Step 4: 运行确认通过**

```bash
./gradlew :app:testDebugUnitTest --tests "lab.mocklocation.core.InjectionStateMachineTest"
```
Expected: `BUILD SUCCESSFUL`,9 个测试全过。

- [ ] **Step 5: Commit**

```bash
git add app/src/main/kotlin/lab/mocklocation/core/InjectionState.kt \
        app/src/main/kotlin/lab/mocklocation/core/InjectionStateMachine.kt \
        app/src/test/kotlin/lab/mocklocation/core/InjectionStateMachineTest.kt
git commit -m "feat(core): injection state machine with effects"
```

---

### Task 4: ServiceCommand 与 CommandCodec(TDD)

**Files:**
- Test: `app/src/test/kotlin/lab/mocklocation/core/CommandCodecTest.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/core/ServiceCommand.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/core/CommandCodec.kt`

- [ ] **Step 1: 写失败测试**

`app/src/test/kotlin/lab/mocklocation/core/CommandCodecTest.kt`:
```kotlin
package lab.mocklocation.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandCodecTest {

    @Test fun `start 编解码往返`() {
        assertEquals(ServiceCommand.Start, CommandCodec.decode(CommandCodec.encode(ServiceCommand.Start)))
    }

    @Test fun `stop 编解码往返`() {
        assertEquals(ServiceCommand.Stop, CommandCodec.decode(CommandCodec.encode(ServiceCommand.Stop)))
    }

    @Test fun `update 编解码往返且坐标无损`() {
        val command = ServiceCommand.Update(Coordinates(39.908722, 116.397499))
        assertEquals(command, CommandCodec.decode(CommandCodec.encode(command)))
    }

    @Test fun `update 坐标超界 decode 返回 null`() {
        assertNull(CommandCodec.decode(mapOf("action" to "update", "lat" to "91", "lng" to "0")))
    }

    @Test fun `update 缺分量 decode 返回 null`() {
        assertNull(CommandCodec.decode(mapOf("action" to "update", "lat" to "39.9")))
    }

    @Test fun `未知 action 与空 map 返回 null`() {
        assertNull(CommandCodec.decode(mapOf("action" to "bogus")))
        assertNull(CommandCodec.decode(emptyMap()))
    }
}
```

- [ ] **Step 2: 运行确认失败**

```bash
./gradlew :app:testDebugUnitTest --tests "lab.mocklocation.core.CommandCodecTest"
```
Expected: 编译失败(类不存在)。

- [ ] **Step 3: 实现命令与编解码**

`app/src/main/kotlin/lab/mocklocation/core/ServiceCommand.kt`:
```kotlin
package lab.mocklocation.core

/** UI → 服务的命令。 */
sealed interface ServiceCommand {
    data object Start : ServiceCommand
    data object Stop : ServiceCommand
    data class Update(val target: Coordinates) : ServiceCommand
}
```

`app/src/main/kotlin/lab/mocklocation/core/CommandCodec.kt`:
```kotlin
package lab.mocklocation.core

/** ServiceCommand ↔ Map<String,String> 编解码(Android 无关;Intent 桥接在 ServiceIntents)。 */
object CommandCodec {
    private const val KEY_ACTION = "action"
    private const val KEY_LAT = "lat"
    private const val KEY_LNG = "lng"
    private const val ACTION_START = "start"
    private const val ACTION_STOP = "stop"
    private const val ACTION_UPDATE = "update"

    fun encode(command: ServiceCommand): Map<String, String> = when (command) {
        ServiceCommand.Start -> mapOf(KEY_ACTION to ACTION_START)
        ServiceCommand.Stop -> mapOf(KEY_ACTION to ACTION_STOP)
        is ServiceCommand.Update -> mapOf(
            KEY_ACTION to ACTION_UPDATE,
            KEY_LAT to command.target.latitude.toString(),
            KEY_LNG to command.target.longitude.toString(),
        )
    }

    fun decode(extras: Map<String, String>): ServiceCommand? = when (extras[KEY_ACTION]) {
        ACTION_START -> ServiceCommand.Start
        ACTION_STOP -> ServiceCommand.Stop
        ACTION_UPDATE -> {
            val lat = extras[KEY_LAT]?.toDoubleOrNull() ?: return null
            val lng = extras[KEY_LNG]?.toDoubleOrNull() ?: return null
            runCatching { Coordinates(lat, lng) }.getOrNull()?.let(ServiceCommand::Update)
        }
        else -> null
    }
}
```

- [ ] **Step 4: 运行确认通过**

```bash
./gradlew :app:testDebugUnitTest --tests "lab.mocklocation.core.CommandCodecTest"
```
Expected: `BUILD SUCCESSFUL`,6 个测试全过。

- [ ] **Step 5: Commit**

```bash
git add app/src/main/kotlin/lab/mocklocation/core/ServiceCommand.kt \
        app/src/main/kotlin/lab/mocklocation/core/CommandCodec.kt \
        app/src/test/kotlin/lab/mocklocation/core/CommandCodecTest.kt
git commit -m "feat(core): service command codec"
```

---

### Task 5: InjectionStateStore 状态总线(TDD)

**Files:**
- Test: `app/src/test/kotlin/lab/mocklocation/core/InjectionStateStoreTest.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/core/InjectionStateStore.kt`

- [ ] **Step 1: 写失败测试**

`app/src/test/kotlin/lab/mocklocation/core/InjectionStateStoreTest.kt`:
```kotlin
package lab.mocklocation.core

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class InjectionStateStoreTest {

    @Test fun `publish 后订阅者读到新状态`() = runTest {
        val state = InjectionState.Injecting(Coordinates(1.0, 2.0), emptyMap(), null)
        InjectionStateStore.publish(state)
        assertEquals(state, InjectionStateStore.state.first())
    }

    @Test fun `连续 publish 读到最新值`() = runTest {
        InjectionStateStore.publish(InjectionState.Idle)
        InjectionStateStore.publish(InjectionState.Starting)
        assertEquals(InjectionState.Starting, InjectionStateStore.state.first())
    }
}
```

- [ ] **Step 2: 运行确认失败**

```bash
./gradlew :app:testDebugUnitTest --tests "lab.mocklocation.core.InjectionStateStoreTest"
```
Expected: 编译失败(类不存在)。

- [ ] **Step 3: 实现状态总线**

`app/src/main/kotlin/lab/mocklocation/core/InjectionStateStore.kt`:
```kotlin
package lab.mocklocation.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 进程内状态总线:服务写入,UI/悬浮窗订阅。 */
object InjectionStateStore {
    private val _state = MutableStateFlow<InjectionState>(InjectionState.Idle)
    val state: StateFlow<InjectionState> = _state.asStateFlow()

    fun publish(newState: InjectionState) {
        _state.value = newState
    }
}
```

- [ ] **Step 4: 运行确认通过**

```bash
./gradlew :app:testDebugUnitTest
```
Expected: `BUILD SUCCESSFUL`(含前三个测试类共 26 个测试)。

- [ ] **Step 5: Commit**

```bash
git add app/src/main/kotlin/lab/mocklocation/core/InjectionStateStore.kt \
        app/src/test/kotlin/lab/mocklocation/core/InjectionStateStoreTest.kt
git commit -m "feat(core): injection state store as StateFlow bus"
```

---

### Task 6: Android 基础层(存储、Intent 桥、注入器、检查器)

**Files:**
- Create: `app/src/main/kotlin/lab/mocklocation/inject/TargetStore.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/inject/ServiceIntents.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/inject/LocationInjector.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/check/PermissionChecks.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/check/MockLocationChecker.kt`

这些类直接依赖 Android 框架,不做 JVM 单测(注入链路走 Task 7 的真机验证);本任务以编译通过为准。

- [ ] **Step 1: 写全部五个文件**

`app/src/main/kotlin/lab/mocklocation/inject/TargetStore.kt`:
```kotlin
package lab.mocklocation.inject

import android.content.Context
import lab.mocklocation.core.Coordinates

/** SharedPreferences 持久化:最后注入点 + 是否在注入(用于进程被杀后恢复)。 */
class TargetStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun save(target: Coordinates) {
        prefs.edit()
            .putLong(KEY_LAT, target.latitude.toRawBits())
            .putLong(KEY_LNG, target.longitude.toRawBits())
            .apply()
    }

    fun load(): Coordinates? {
        if (!prefs.contains(KEY_LAT) || !prefs.contains(KEY_LNG)) return null
        val lat = Double.fromBits(prefs.getLong(KEY_LAT, 0L))
        val lng = Double.fromBits(prefs.getLong(KEY_LNG, 0L))
        return runCatching { Coordinates(lat, lng) }.getOrNull()
    }

    fun setInjecting(injecting: Boolean) {
        prefs.edit().putBoolean(KEY_INJECTING, injecting).apply()
    }

    fun wasInjecting(): Boolean = prefs.getBoolean(KEY_INJECTING, false)

    private companion object {
        const val PREFS = "mock_target"
        const val KEY_LAT = "lat_bits"
        const val KEY_LNG = "lng_bits"
        const val KEY_INJECTING = "injecting"
    }
}
```

`app/src/main/kotlin/lab/mocklocation/inject/ServiceIntents.kt`:
```kotlin
package lab.mocklocation.inject

import android.content.Context
import android.content.Intent
import lab.mocklocation.core.CommandCodec
import lab.mocklocation.core.ServiceCommand

/** ServiceCommand ↔ Intent 桥接(extras 为字符串键值,由 CommandCodec 保证协议)。 */
object ServiceIntents {
    const val EXTRA_PREFIX = "lab.mocklocation.extra."

    fun intentFor(context: Context, command: ServiceCommand): Intent {
        val intent = Intent(context, MockLocationService::class.java)
        CommandCodec.encode(command).forEach { (key, value) ->
            intent.putExtra(EXTRA_PREFIX + key, value)
        }
        return intent
    }

    fun commandFrom(intent: Intent?): ServiceCommand? {
        intent ?: return null
        val map = buildMap {
            intent.extras?.keySet()?.forEach { key ->
                if (key.startsWith(EXTRA_PREFIX)) {
                    intent.extras?.getString(key)?.let { put(key.removePrefix(EXTRA_PREFIX), it) }
                }
            }
        }
        return CommandCodec.decode(map)
    }
}
```

`app/src/main/kotlin/lab/mocklocation/inject/LocationInjector.kt`:
```kotlin
package lab.mocklocation.inject

import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import lab.mocklocation.core.Coordinates
import lab.mocklocation.core.ProviderHealth

/** LocationManager 测试提供器封装:注册/注入/注销。 */
class LocationInjector(private val locationManager: LocationManager) {

    private val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    private val registered = mutableListOf<String>()

    /**
     * 注册并启用测试提供器,返回各 provider 健康度。
     * gps 必须成功,否则注销全部并抛 SecurityException。
     * 本应用未被选为"模拟位置信息应用"时同样抛 SecurityException。
     */
    fun register(): Map<String, ProviderHealth> {
        val result = linkedMapOf<String, ProviderHealth>()
        for (provider in providers) {
            val ok = runCatching {
                locationManager.addTestProvider(
                    provider, false, provider == LocationManager.GPS_PROVIDER, false, false,
                    true, true, true, Criteria.POWER_LOW, Criteria.ACCURACY_FINE,
                )
                locationManager.setTestProviderEnabled(provider, true)
            }.isSuccess
            if (ok) registered.add(provider)
            result[provider] = if (ok) ProviderHealth.HEALTHY else ProviderHealth.UNAVAILABLE
        }
        if (result[LocationManager.GPS_PROVIDER] != ProviderHealth.HEALTHY) {
            unregister()
            throw SecurityException("gps test provider unavailable")
        }
        return result
    }

    /** 向所有已注册 provider 写入一次目标坐标。 */
    fun inject(target: Coordinates) {
        val now = System.currentTimeMillis()
        val nowNanos = SystemClock.elapsedRealtimeNanos()
        for (provider in registered) {
            val location = Location(provider).apply {
                latitude = target.latitude
                longitude = target.longitude
                accuracy = 5f
                time = now
                elapsedRealtimeNanos = nowNanos
            }
            runCatching { locationManager.setTestProviderLocation(provider, location) }
        }
    }

    fun unregister() {
        for (provider in registered) {
            runCatching { locationManager.setTestProviderEnabled(provider, false) }
            runCatching { locationManager.removeTestProvider(provider) }
        }
        registered.clear()
    }
}
```

`app/src/main/kotlin/lab/mocklocation/check/PermissionChecks.kt`:
```kotlin
package lab.mocklocation.check

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

fun hasFineLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
```

`app/src/main/kotlin/lab/mocklocation/check/MockLocationChecker.kt`:
```kotlin
package lab.mocklocation.check

import android.app.AppOpsManager
import android.content.Context
import android.os.Process

/** 检查本应用是否已被选为系统"模拟位置信息应用"。 */
class MockLocationChecker(private val context: Context) {

    fun isMockLocationApp(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        return ops.unsafeCheckOpNoThrow(
            "android:mock_location", Process.myUid(), context.packageName,
        ) == AppOpsManager.MODE_ALLOWED
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
./gradlew assembleDebug
```
Expected: `BUILD SUCCESSFUL`。注意:此时 manifest 里声明了 `.inject.MockLocationService` 但类还不存在——manifest 的 service 引用是字符串,不参与编译检查,**编译会通过**;Task 7 才创建该类。

- [ ] **Step 3: Commit**

```bash
git add app/src/main/kotlin/lab/mocklocation/inject app/src/main/kotlin/lab/mocklocation/check
git commit -m "feat(inject): target store, intent bridge, location injector, checkers"
```

---

### Task 7: MockLocationService 与通知(含 adb 端到端验证)

**Files:**
- Create: `app/src/main/kotlin/lab/mocklocation/inject/NotificationHelper.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/inject/MockLocationService.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/overlay/OverlayController.kt`

- [ ] **Step 1: 写通知助手与悬浮窗控制器**

`app/src/main/kotlin/lab/mocklocation/inject/NotificationHelper.kt`:
```kotlin
package lab.mocklocation.inject

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import lab.mocklocation.MainActivity
import lab.mocklocation.core.ServiceCommand

object NotificationHelper {
    const val CHANNEL_ID = "mock_location"
    const val NOTIFICATION_ID = 1

    fun ensureChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "模拟定位", NotificationManager.IMPORTANCE_LOW),
            )
    }

    fun buildNotification(context: Context, text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            context, 1, ServiceIntents.intentFor(context, ServiceCommand.Stop),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("模拟定位运行中")
            .setContentText(text)
            .setContentIntent(openIntent)
            .addAction(0, "停止", stopIntent)
            .setOngoing(true)
            .build()
    }
}
```

`app/src/main/kotlin/lab/mocklocation/overlay/OverlayController.kt`:
```kotlin
package lab.mocklocation.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import lab.mocklocation.core.InjectionState
import lab.mocklocation.core.InjectionStateStore

/** 悬浮状态指示:可拖动文本 chip,订阅状态总线。权限不足时静默不显示。 */
class OverlayController(private val context: Context) {

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var view: TextView? = null

    fun canDraw(): Boolean = Settings.canDrawOverlays(context)

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (view != null || !canDraw()) return
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 300
        }

        val chip = TextView(context).apply {
            setBackgroundColor(0xCC222222.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(24, 12, 24, 12)
            text = "模拟定位待机"
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        chip.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = params.x; startY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - downX).toInt()
                    params.y = startY + (event.rawY - downY).toInt()
                    windowManager.updateViewLayout(chip, params)
                    true
                }
                else -> false
            }
        }

        windowManager.addView(chip, params)
        view = chip
        scope.launch {
            InjectionStateStore.state.collectLatest { state ->
                chip.text = when (state) {
                    is InjectionState.Injecting -> "注入中 ${state.target}"
                    is InjectionState.Error -> "错误: ${state.reason}"
                    InjectionState.Starting -> "启动中…"
                    InjectionState.Idle -> "模拟定位待机"
                }
            }
        }
    }

    fun hide() {
        view?.let { windowManager.removeView(it) }
        view = null
    }

    fun destroy() {
        hide()
        scope.cancel()
    }
}
```

- [ ] **Step 2: 写 MockLocationService**

`app/src/main/kotlin/lab/mocklocation/inject/MockLocationService.kt`:
```kotlin
package lab.mocklocation.inject

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import lab.mocklocation.core.Coordinates
import lab.mocklocation.core.Effect
import lab.mocklocation.core.InjectionEvent
import lab.mocklocation.core.InjectionState
import lab.mocklocation.core.InjectionStateMachine
import lab.mocklocation.core.InjectionStateStore
import lab.mocklocation.core.ServiceCommand
import lab.mocklocation.overlay.OverlayController

/** 前台注入服务:接收命令 Intent,由纯函数状态机驱动,副作用在本类执行。 */
class MockLocationService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val stateMachine = InjectionStateMachine()

    private lateinit var locationManager: LocationManager
    private lateinit var injector: LocationInjector
    private lateinit var targetStore: TargetStore
    private lateinit var overlay: OverlayController

    private var loopJob: Job? = null
    private var state: InjectionState = InjectionState.Idle
    @Volatile private var target: Coordinates? = null

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(LocationManager::class.java)
        injector = LocationInjector(locationManager)
        targetStore = TargetStore(this)
        overlay = OverlayController(this)
        target = targetStore.load()
        NotificationHelper.ensureChannel(this)
        if (targetStore.wasInjecting() && target != null) {
            dispatch(InjectionEvent.Start) // 进程被杀后自动恢复注入
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (val command = ServiceIntents.commandFrom(intent)) {
            null -> Unit // 系统以 null intent 重启服务:onCreate 已恢复
            ServiceCommand.Start -> dispatch(InjectionEvent.Start)
            ServiceCommand.Stop -> {
                dispatch(InjectionEvent.Stop)
                if (state is InjectionState.Idle) stopSelf()
            }
            is ServiceCommand.Update -> {
                target = command.target
                targetStore.save(command.target)
                dispatch(InjectionEvent.Update(command.target))
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        loopJob?.cancel()
        overlay.destroy()
        runCatching { injector.unregister() }
        targetStore.setInjecting(false)
        InjectionStateStore.publish(InjectionState.Idle)
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dispatch(event: InjectionEvent) {
        val (newState, effects) = stateMachine.reduce(state, event)
        state = newState
        InjectionStateStore.publish(newState)
        effects.forEach(::execute)
    }

    private fun execute(effect: Effect) {
        when (effect) {
            Effect.RegisterProviders -> registerProviders()
            Effect.UnregisterProviders -> {
                injector.unregister()
                targetStore.setInjecting(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
            }
            Effect.StartLoop -> startLoop()
            Effect.StopLoop -> {
                loopJob?.cancel()
                loopJob = null
                overlay.hide()
            }
            is Effect.Retarget -> Unit // target 已在 onStartCommand 更新并持久化
        }
    }

    private fun registerProviders() {
        try {
            val health = injector.register()
            startForegroundNotification()
            overlay.show()
            dispatch(InjectionEvent.StartSucceeded(health, target ?: DEFAULT_TARGET))
        } catch (e: SecurityException) {
            dispatch(InjectionEvent.StartFailed(InjectionState.Reason.NEED_MOCK_APP))
        }
    }

    private fun startLoop() {
        targetStore.setInjecting(true)
        loopJob = scope.launch {
            while (isActive) {
                if (!locationManager.isLocationEnabled) {
                    dispatch(InjectionEvent.LocationTurnedOff)
                    break
                }
                target?.let { injector.inject(it) }
                dispatch(InjectionEvent.WriteTick(System.currentTimeMillis()))
                delay(1_000)
            }
        }
    }

    private fun startForegroundNotification() {
        val notification = NotificationHelper.buildNotification(this, target?.toString() ?: "")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } else {
            startForeground(NotificationHelper.NOTIFICATION_ID, notification)
        }
    }

    private companion object {
        val DEFAULT_TARGET = Coordinates(39.908722, 116.397499) // 北京·天安门
    }
}
```

- [ ] **Step 2: 编译并安装**

```bash
./gradlew installDebug
```
Expected: `BUILD SUCCESSFUL`,APK 已装到设备。

- [ ] **Step 3: 真机准备(一次性手动 + adb 授权)**

1. 设备上:设置 → 系统和更新 → 开发人员选项 → 「选择模拟位置信息应用」→ 选 **Mock Location Lab**(HarmonyOS 菜单词汇可能略有差异)。
2. adb 授予定位与通知权限(本任务尚无 UI 申请流程):

```bash
adb shell pm grant lab.mocklocation android.permission.ACCESS_FINE_LOCATION
adb shell pm grant lab.mocklocation android.permission.ACCESS_COARSE_LOCATION
adb shell pm grant lab.mocklocation android.permission.POST_NOTIFICATIONS
```

- [ ] **Step 4: adb 启动注入并验证**

```bash
adb shell am start-foreground-service -n lab.mocklocation/.inject.MockLocationService \
  --es lab.mocklocation.extra.action start
```
Expected:
- 通知栏出现「模拟定位运行中」,带「停止」动作。
- 打开**高德地图**(勿用腾讯地图)→ 定位点跳到**北京天安门**(默认坐标 39.908722, 116.397499)。

```bash
adb shell am start-foreground-service -n lab.mocklocation/.inject.MockLocationService \
  --es lab.mocklocation.extra.action stop
```
Expected: 通知消失;高德地图定位恢复真实位置。

若高德未跳变:查 `adb logcat -s MockLocationService` 与 `adb shell dumpsys location | grep -A2 mock`,确认 mock app 选择是否生效。

- [ ] **Step 5: Commit**

```bash
git add app/src/main/kotlin/lab/mocklocation/inject/NotificationHelper.kt \
        app/src/main/kotlin/lab/mocklocation/inject/MockLocationService.kt \
        app/src/main/kotlin/lab/mocklocation/overlay
git commit -m "feat(service): foreground injection service with notification and overlay"
```

---

### Task 8: MainActivity、主题与 Onboarding(权限引导)

**Files:**
- Create: `app/src/main/kotlin/lab/mocklocation/ui/Theme.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/ui/OnboardingScreen.kt`
- Modify: `app/src/main/kotlin/lab/mocklocation/MainActivity.kt`(替换 Task 1 的占位)

- [ ] **Step 1: 写主题与 Onboarding 屏**

`app/src/main/kotlin/lab/mocklocation/ui/Theme.kt`:
```kotlin
package lab.mocklocation.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(), content = content)
}
```

`app/src/main/kotlin/lab/mocklocation/ui/OnboardingScreen.kt`:
```kotlin
package lab.mocklocation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(
    hasLocationPermission: Boolean,
    isMockApp: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text("准备模拟定位", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(24.dp))

        Text("1. 定位权限:${if (hasLocationPermission) "已授予" else "未授予"}")
        if (!hasLocationPermission) {
            Spacer(Modifier.height(8.dp))
            Button(onClick = onRequestPermissions) { Text("授予定位权限") }
        }

        Spacer(Modifier.height(16.dp))

        Text("2. 模拟位置信息应用:${if (isMockApp) "已选择本应用" else "未选择"}")
        if (!isMockApp) {
            Spacer(Modifier.height(8.dp))
            Text("点击下方按钮打开开发者选项,找到「选择模拟位置信息应用」,选择 Mock Location Lab。")
            Spacer(Modifier.height(8.dp))
            Button(onClick = onOpenDeveloperSettings) { Text("打开开发者选项") }
        }
    }
}
```

- [ ] **Step 2: 替换 MainActivity(地图区暂时占位,Task 9 填充)**

`app/src/main/kotlin/lab/mocklocation/MainActivity.kt`:
```kotlin
package lab.mocklocation

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import lab.mocklocation.check.MockLocationChecker
import lab.mocklocation.check.hasFineLocationPermission
import lab.mocklocation.ui.AppTheme
import lab.mocklocation.ui.OnboardingScreen
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // osmdroid 要求设置 User-Agent(瓦片使用政策)
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = packageName
        setContent { AppTheme { MainScreen() } }
    }
}

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val checker = remember { MockLocationChecker(context.applicationContext) }
    var hasLocationPermission by remember { mutableStateOf(hasFineLocationPermission(context)) }
    var isMockApp by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
    }

    val requestPermissions = {
        val needed = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(needed.toTypedArray())
    }

    LaunchedEffect(Unit) {
        if (!hasFineLocationPermission(context)) requestPermissions()
    }

    // 每次回到前台复查(用户可能刚在开发者选项里选了本应用)
    LifecycleResumeEffect(Unit) {
        isMockApp = checker.isMockLocationApp()
        hasLocationPermission = hasFineLocationPermission(context)
        onPauseOrDispose { }
    }

    Column(Modifier.fillMaxSize()) {
        if (!hasLocationPermission || !isMockApp) {
            OnboardingScreen(
                hasLocationPermission = hasLocationPermission,
                isMockApp = isMockApp,
                onRequestPermissions = requestPermissions,
                onOpenDeveloperSettings = {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                },
            )
        } else {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("地图占位(Task 9 接入 osmdroid)")
            }
        }
    }
}
```

- [ ] **Step 3: 编译安装并手动验证权限流程**

```bash
./gradlew installDebug
adb shell am start -n lab.mocklocation/.MainActivity
```
Expected:
1. 首次启动弹出系统权限请求(定位 + 通知);授予后 Onboarding 显示「1. 定位权限:已授予」。
2. 若本应用已是模拟位置应用(Task 7 已设置),直接进入主界面显示「地图占位」;否则显示第 2 步引导,点「打开开发者选项」可跳转。

- [ ] **Step 4: Commit**

```bash
git add app/src/main/kotlin/lab/mocklocation/MainActivity.kt app/src/main/kotlin/lab/mocklocation/ui
git commit -m "feat(ui): theme, onboarding flow, permission requests"
```

---

### Task 9: MapScreen(osmdroid 地图点选)

**Files:**
- Create: `app/src/main/kotlin/lab/mocklocation/ui/MapScreen.kt`
- Modify: `app/src/main/kotlin/lab/mocklocation/MainActivity.kt`(把占位 Box 换成 MapScreen)

- [ ] **Step 1: 写 MapScreen**

`app/src/main/kotlin/lab/mocklocation/ui/MapScreen.kt`:
```kotlin
package lab.mocklocation.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import lab.mocklocation.core.Coordinates
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

@Composable
fun MapScreen(
    target: Coordinates?,
    onPick: (Coordinates) -> Unit,
    modifier: Modifier = Modifier,
) {
    var marker by remember { mutableStateOf<Marker?>(null) }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(12.0)
                controller.setCenter(GeoPoint(39.908722, 116.397499)) // 默认北京
                overlays.add(
                    MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                            onPick(Coordinates(p.latitude, p.longitude))
                            return true
                        }
                        override fun longPressHelper(p: GeoPoint): Boolean = false
                    }),
                )
            }
        },
        update = { mapView ->
            marker?.let { mapView.overlays.remove(it) }
            marker = null
            if (target != null) {
                val newMarker = Marker(mapView).apply {
                    position = GeoPoint(target.latitude, target.longitude)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "目标点"
                }
                mapView.overlays.add(newMarker)
                marker = newMarker
                mapView.controller.animateTo(GeoPoint(target.latitude, target.longitude))
            }
            mapView.invalidate()
        },
    )
}
```

- [ ] **Step 2: MainActivity 接入 MapScreen**

把 `MainScreen` 中的占位 `Box` 替换为:

```kotlin
        } else {
            MapScreen(
                target = null,
                onPick = { /* Task 10 接线 */ },
                modifier = Modifier.weight(1f),
            )
        }
```

并在 import 区加入 `import lab.mocklocation.ui.MapScreen`。

- [ ] **Step 3: 编译安装并手动验证**

```bash
./gradlew installDebug
adb shell am start -n lab.mocklocation/.MainActivity
```
Expected: 主界面显示 OpenStreetMap 地图(国内加载瓦片可能慢,属已知限制,空白网格不影响点选);双指缩放正常;点击地图无崩溃(logcat 无异常)。

> 已知限制:MAPNIK 瓦片在大陆网络下可能加载缓慢或失败;Task 10 完成后点选选点仍可用。备选:后续把 tile source 换为国内镜像。

- [ ] **Step 4: Commit**

```bash
git add app/src/main/kotlin/lab/mocklocation/ui/MapScreen.kt app/src/main/kotlin/lab/mocklocation/MainActivity.kt
git commit -m "feat(ui): osmdroid map with tap-to-pick marker"
```

---

### Task 10: MainViewModel 与 ControlPanel(全链路接线)

**Files:**
- Create: `app/src/main/kotlin/lab/mocklocation/ui/MainViewModel.kt`
- Create: `app/src/main/kotlin/lab/mocklocation/ui/ControlPanel.kt`
- Modify: `app/src/main/kotlin/lab/mocklocation/MainActivity.kt`(接 ViewModel,完整接线)

- [ ] **Step 1: 写 MainViewModel**

`app/src/main/kotlin/lab/mocklocation/ui/MainViewModel.kt`:
```kotlin
package lab.mocklocation.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import lab.mocklocation.core.Coordinates
import lab.mocklocation.core.InjectionState
import lab.mocklocation.core.InjectionStateStore
import lab.mocklocation.core.ServiceCommand
import lab.mocklocation.inject.ServiceIntents
import lab.mocklocation.inject.TargetStore

data class UiState(
    val injection: InjectionState = InjectionState.Idle,
    val target: Coordinates? = null,
    val inputText: String = "",
    val inputError: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val targetStore = TargetStore(app)
    private val _ui = MutableStateFlow(UiState(target = targetStore.load()))
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    init {
        InjectionStateStore.state
            .onEach { s -> _ui.update { it.copy(injection = s) } }
            .launchIn(viewModelScope)
    }

    fun onInputChange(text: String) {
        _ui.update { it.copy(inputText = text, inputError = null) }
    }

    fun onMapPick(coords: Coordinates) = select(coords)

    fun onParseInput() {
        val parsed = Coordinates.parse(_ui.value.inputText)
        if (parsed == null) {
            _ui.update { it.copy(inputError = "无法解析坐标,示例:39.9087, 116.3975") }
        } else {
            _ui.update { it.copy(inputError = null) }
            select(parsed)
        }
    }

    private fun select(coords: Coordinates) {
        targetStore.save(coords)
        _ui.update { it.copy(target = coords) }
        if (_ui.value.injection is InjectionState.Injecting) {
            send(ServiceCommand.Update(coords))
        }
    }

    fun onStart() = send(ServiceCommand.Start)

    fun onStop() = send(ServiceCommand.Stop)

    private fun send(command: ServiceCommand) {
        val intent = ServiceIntents.intentFor(getApplication(), command)
        getApplication<Application>().startForegroundService(intent)
    }
}
```

- [ ] **Step 2: 写 ControlPanel**

`app/src/main/kotlin/lab/mocklocation/ui/ControlPanel.kt`:
```kotlin
package lab.mocklocation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import lab.mocklocation.core.InjectionState
import lab.mocklocation.core.ProviderHealth

@Composable
fun ControlPanel(
    state: UiState,
    onInputChange: (String) -> Unit,
    onParse: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
) {
    Surface(tonalElevation = 3.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            OutlinedTextField(
                value = state.inputText,
                onValueChange = onInputChange,
                label = { Text("纬度, 经度") },
                isError = state.inputError != null,
                supportingText = { state.inputError?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onParse, modifier = Modifier.weight(1f)) { Text("解析") }
                when (state.injection) {
                    is InjectionState.Injecting ->
                        Button(onClick = onStop, modifier = Modifier.weight(1f)) { Text("停止模拟") }
                    else ->
                        Button(
                            onClick = onStart,
                            enabled = state.target != null,
                            modifier = Modifier.weight(1f),
                        ) { Text("开始模拟") }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("目标: ${state.target?.toString() ?: "未选择(点地图或输入坐标)"}")
            InjectionStatusText(state.injection)
            TextButton(onClick = onOpenOverlaySettings) { Text("开启悬浮窗权限") }
        }
    }
}

@Composable
private fun InjectionStatusText(state: InjectionState) {
    val text = when (state) {
        InjectionState.Idle -> "状态: 待机"
        InjectionState.Starting -> "状态: 启动中…"
        is InjectionState.Error -> "状态: 错误 ${state.reason}"
        is InjectionState.Injecting -> buildString {
            append("状态: 注入中")
            state.lastWriteEpochMs?.let {
                val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                append(" · 最近写入 ${fmt.format(Date(it))}")
            }
            state.providers.forEach { (name, health) ->
                append("\n  $name: ${if (health == ProviderHealth.HEALTHY) "正常" else "不可用"}")
            }
        }
    }
    Text(text, style = MaterialTheme.typography.bodyMedium)
}
```

- [ ] **Step 3: MainActivity 完整接线**

`app/src/main/kotlin/lab/mocklocation/MainActivity.kt` 完整替换为:

```kotlin
package lab.mocklocation

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import lab.mocklocation.check.MockLocationChecker
import lab.mocklocation.check.hasFineLocationPermission
import lab.mocklocation.ui.AppTheme
import lab.mocklocation.ui.ControlPanel
import lab.mocklocation.ui.MainViewModel
import lab.mocklocation.ui.MapScreen
import lab.mocklocation.ui.OnboardingScreen
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // osmdroid 要求设置 User-Agent(瓦片使用政策)
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = packageName
        setContent { AppTheme { MainScreen() } }
    }
}

@Composable
fun MainScreen(vm: MainViewModel = viewModel()) {
    val ui by vm.ui.collectAsState()
    val context = LocalContext.current
    val checker = remember { MockLocationChecker(context.applicationContext) }
    var hasLocationPermission by remember { mutableStateOf(hasFineLocationPermission(context)) }
    var isMockApp by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
    }

    val requestPermissions = {
        val needed = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(needed.toTypedArray())
    }

    LaunchedEffect(Unit) {
        if (!hasFineLocationPermission(context)) requestPermissions()
    }

    LifecycleResumeEffect(Unit) {
        isMockApp = checker.isMockLocationApp()
        hasLocationPermission = hasFineLocationPermission(context)
        onPauseOrDispose { }
    }

    Column(Modifier.fillMaxSize()) {
        if (!hasLocationPermission || !isMockApp) {
            OnboardingScreen(
                hasLocationPermission = hasLocationPermission,
                isMockApp = isMockApp,
                onRequestPermissions = requestPermissions,
                onOpenDeveloperSettings = {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                },
            )
        } else {
            MapScreen(
                target = ui.target,
                onPick = vm::onMapPick,
                modifier = Modifier.weight(1f),
            )
            ControlPanel(
                state = ui,
                onInputChange = vm::onInputChange,
                onParse = vm::onParseInput,
                onStart = vm::onStart,
                onStop = vm::onStop,
                onOpenOverlaySettings = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        ),
                    )
                },
            )
        }
    }
}
```

- [ ] **Step 4: 全量测试 + 编译安装**

```bash
./gradlew testDebugUnitTest installDebug
```
Expected: 单测全过,安装成功。

- [ ] **Step 5: 真机全链路验收(spec §8 清单 1–5)**

1. ✅ 开发者选项 → 模拟位置信息应用 → 选 Mock Location Lab(Task 7 已做则跳过)。
2. App 内:输入 `31.2304, 121.4737`(上海)点「解析」,或直接在地图上点选 → 目标行显示坐标。
3. 点「开始模拟」→ 状态变「注入中」,gps 显示「正常」,最近写入时间每秒刷新;通知栏有常驻通知;悬浮 chip(若已授权悬浮窗)显示「注入中 …」。
4. 打开高德地图 → 定位跳到目标点。
5. 点「停止模拟」→ 通知消失;高德恢复真实位置。

- [ ] **Step 6: Commit**

```bash
git add app/src/main/kotlin/lab/mocklocation/ui/MainViewModel.kt \
        app/src/main/kotlin/lab/mocklocation/ui/ControlPanel.kt \
        app/src/main/kotlin/lab/mocklocation/MainActivity.kt
git commit -m "feat(ui): viewmodel + control panel, full injection wiring"
```

---

### Task 11: 持久化恢复验证 + README + 最终验收

**Files:**
- Create: `README.md`

- [ ] **Step 1: 验证杀进程恢复(spec §8 清单 6)**

在注入进行中执行:

```bash
adb shell am force-stop lab.mocklocation  # 强杀进程
adb shell am start -n lab.mocklocation/.MainActivity  # 重新进入
```
Expected: App 重启后状态恢复为「注入中」,目标坐标仍在;高德地图仍显示目标点(服务经 START_STICKY + TargetStore 恢复)。

> 若 force-stop 后 START_STICKY 重启被华为系统拦截(国产 ROM 常见限制),则重进 App 后需手动点「开始模拟」——此时 TargetStore 里坐标仍在,一键恢复即可。两种情况都视为通过,README 中如实记录实际行为。

- [ ] **Step 2: 写 README**

`README.md`:
```markdown
# Mock Location Lab

用于技术学习的 Android 虚拟定位(Mock Location)实验项目:osmdroid 地图选点,
前台服务经 `LocationManager` 测试提供器向全系统持续注入坐标。
仅使用 Android 官方开发者机制,不含任何针对第三方 App 的反检测逻辑。

## 构建

```bash
export JAVA_TOOL_OPTIONS="-Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=7890 -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7890"  # 仅首次下载 wrapper 需要
./gradlew installDebug
```

需要:JDK 17,Android SDK(api-35),`local.properties` 指向 SDK 路径。

## 使用

1. 系统开发者选项 → 「选择模拟位置信息应用」→ 选 Mock Location Lab。
2. App 内授予定位/通知权限;地图点选或输入经纬度。
3. 点「开始模拟」;用高德/百度地图验证(腾讯地图可能不生效)。
4. 「停止模拟」恢复真实定位。

## 架构

- `core/`:零 Android 依赖纯逻辑 —— `Coordinates`(解析校验)、
  `InjectionStateMachine`(状态机+副作用)、`CommandCodec`、`InjectionStateStore`(StateFlow 总线)。
- `inject/`:`LocationInjector`(测试提供器封装)、`MockLocationService`(前台服务)、
  `TargetStore`(SharedPreferences 持久化)、`ServiceIntents`(Intent 桥)。
- `overlay/`:悬浮状态指示。
- `ui/`:Compose —— Onboarding / Map(osmdroid)/ ControlPanel / MainViewModel。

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
```

- [ ] **Step 3: 最终全量验证**

```bash
./gradlew clean testDebugUnitTest installDebug
```
Expected: `BUILD SUCCESSFUL`;设备上按 Task 10 Step 5 清单再过一遍 1–5。

- [ ] **Step 4: Commit**

```bash
git add README.md
git commit -m "docs: readme with build, usage, architecture, known limitations"
```

---

## Self-Review 记录

- **Spec 覆盖**:§4 组件全部落位(Task 2–10);§5 状态机(Task 3);§6 错误处理表(NEED_MOCK_APP→Task 7/8,provider 降级→Task 3/10,LOCATION_OFF→Task 3/7,悬浮窗降级→Task 7,持久化→Task 6/7/11,非法坐标→Task 2);§7 权限(Task 1 manifest + POST_NOTIFICATIONS 偏差已声明);§8 测试(Task 2–5 单测、Task 7/10/11 手动);§9 里程碑 1:1 映射 Task 1–11。
- **类型一致性**:`Coordinates.parse/extract`、`InjectionState.Injecting(target, providers, lastWriteEpochMs)`、`Effect` 五成员、`ServiceIntents.intentFor/commandFrom`、`TargetStore.save/load/setInjecting/wasInjecting`、`NotificationHelper.ensureChannel/buildNotification/NOTIFICATION_ID`、`OverlayController.show/hide/destroy/canDraw` 在定义与调用处一致。
- **占位符**:无;所有步骤含完整代码与命令。
