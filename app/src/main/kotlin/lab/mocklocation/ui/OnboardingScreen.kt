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
    onOpenAppSettings: (() -> Unit)? = null,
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
            if (onOpenAppSettings != null) {
                Spacer(Modifier.height(8.dp))
                Button(onClick = onOpenAppSettings) { Text("打开应用设置") }
            }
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
