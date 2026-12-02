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
import androidx.compose.ui.unit.sp

@Composable
fun OnboardingScreen(
    hasLocationPermission: Boolean,
    isMockApp: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenAppSettings: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            "准备模拟定位",
            style = MaterialTheme.typography.headlineSmall.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
        )
        Spacer(Modifier.height(24.dp))
        RequiredSetupChecklist(
            hasLocationPermission = hasLocationPermission,
            isMockApp = isMockApp,
            onRequestPermissions = onRequestPermissions,
            onOpenDeveloperSettings = onOpenDeveloperSettings,
            onOpenAppSettings = onOpenAppSettings,
        )
    }
}

@Composable
internal fun RequiredSetupChecklist(
    hasLocationPermission: Boolean,
    isMockApp: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onOpenAppSettings: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val titleStyle = MaterialTheme.typography.titleMedium.copy(
        color = MaterialTheme.colorScheme.onSurface,
    )
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 18.sp,
        lineHeight = 27.sp,
        color = MaterialTheme.colorScheme.onSurface,
    )

    Column(modifier) {
        Text(
            "1. 定位权限:${if (hasLocationPermission) "已授予" else "未授予"}",
            style = titleStyle,
        )
        if (!hasLocationPermission) {
            Spacer(Modifier.height(8.dp))
            Text(
                "模拟定位需要精确定位权限。系统弹窗请选择「仅在使用该应用时允许」，并开启「精确位置」。通知权限可选，不影响进入主界面。",
                style = bodyStyle,
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onRequestPermissions) { Text("授予定位权限") }
            if (onOpenAppSettings != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "如果系统不再弹出授权窗口，请打开应用设置，进入「权限 → 位置信息」，选择「仅在使用该应用时允许」并开启「精确位置」。",
                    style = bodyStyle,
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = onOpenAppSettings) { Text("打开应用设置") }
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "2. 模拟位置信息应用:${if (isMockApp) "已选择本应用" else "未选择"}",
            style = titleStyle,
        )
        if (!isMockApp) {
            Spacer(Modifier.height(8.dp))
            Text(
                "需要先在系统开发者选项中选择本应用。若尚未开启开发者选项：进入「设置 → 关于手机」，连续点击「版本号」7 次，并按提示输入锁屏密码。",
                style = bodyStyle,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "然后点击下方按钮打开开发者选项，找到「选择模拟位置信息应用」，选择 Mock Location Lab。找不到时可在系统设置中搜索「模拟位置信息应用」。",
                style = bodyStyle,
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onOpenDeveloperSettings) { Text("打开开发者选项") }
        }
    }
}
