package lab.mocklocation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FirstRunGuideScreen(
    hasLocationPermission: Boolean,
    isMockApp: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenAppSettings: (() -> Unit)?,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var page by rememberSaveable { mutableStateOf(0) }
    val setupReady = hasLocationPermission && isMockApp
    val titleStyle = MaterialTheme.typography.headlineSmall.copy(
        color = MaterialTheme.colorScheme.onSurface,
    )
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 18.sp,
        lineHeight = 27.sp,
        color = MaterialTheme.colorScheme.onSurface,
    )

    BackHandler(enabled = page > 0) { page-- }

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            when (page) {
                0 -> {
                    Text("欢迎使用 Mock Location Lab", style = titleStyle)
                    Spacer(Modifier.height(20.dp))
                    Text("用 3 个步骤完成准备，并学会选择位置、开始和停止模拟。本功能仅用于开发和测试。", style = bodyStyle)
                    Spacer(Modifier.height(16.dp))
                    Text("接下来需要授予定位权限，并在系统开发者选项中选择本应用。跳过后仍需完成这些必要设置。", style = bodyStyle)
                }

                1 -> {
                    Text("完成必要设置", style = titleStyle)
                    Spacer(Modifier.height(20.dp))
                    Text("以下两项都完成后，才能开始使用模拟定位。", style = bodyStyle)
                    Spacer(Modifier.height(20.dp))
                    RequiredSetupChecklist(
                        hasLocationPermission = hasLocationPermission,
                        isMockApp = isMockApp,
                        onRequestPermissions = onRequestPermissions,
                        onOpenDeveloperSettings = onOpenDeveloperSettings,
                        onOpenAppSettings = onOpenAppSettings,
                    )
                    Spacer(Modifier.height(24.dp))
                    Text("开发者选项步骤图解", style = titleStyle)
                    Spacer(Modifier.height(12.dp))
                    DeveloperModeSteps()
                }

                else -> {
                    Text("开始使用模拟定位", style = titleStyle)
                    Spacer(Modifier.height(20.dp))
                    Text("1. 在地图上点一下选择位置；也可以输入「纬度, 经度」，例如 23.118869, 113.320643，然后点「解析」。", style = bodyStyle)
                    Spacer(Modifier.height(12.dp))
                    Text("2. 点「开始模拟」。状态显示「注入中」后，可切换到其他地图应用查看位置。", style = bodyStyle)
                    Spacer(Modifier.height(12.dp))
                    Text("3. 需要停止时，返回本应用点「停止模拟」。", style = bodyStyle)
                    Spacer(Modifier.height(12.dp))
                    Text("4. 左上角菜单中的「收藏地址」可保存和选择常用位置。", style = bodyStyle)
                    Spacer(Modifier.height(12.dp))
                    Text("5. 部分应用可能不采用系统模拟位置；通知和悬浮窗属于辅助功能。", style = bodyStyle)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        when (page) {
            0 -> {
                TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) { Text("跳过教程") }
                Spacer(Modifier.height(4.dp))
                Button(onClick = { page = 1 }, modifier = Modifier.fillMaxWidth()) { Text("开始设置") }
            }

            1 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(onClick = { page = 0 }, modifier = Modifier.weight(1f)) {
                        Text("上一步")
                    }
                    Button(onClick = { page = 2 }, modifier = Modifier.weight(1f)) {
                        Text("下一步:基本用法")
                    }
                }
            }

            else -> {
                if (!setupReady) {
                    Text(
                        "两项必要设置尚未全部完成。请返回上一步完成设置，或跳过教程后按提示继续。",
                        style = bodyStyle,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton(
                    onClick = { page = 1 },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("上一步") }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(onClick = onSkip, modifier = Modifier.weight(1f)) { Text("跳过教程") }
                    Button(
                        onClick = onFinish,
                        enabled = setupReady,
                        modifier = Modifier.weight(1f),
                    ) { Text("完成并开始使用") }
                }
            }
        }
    }
}
