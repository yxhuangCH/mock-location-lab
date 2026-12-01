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
            GpsProviderProbe()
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
