package lab.mocklocation.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lab.mocklocation.R

@Composable
internal fun DeveloperModeSteps(modifier: Modifier = Modifier) {
    val titleStyle = MaterialTheme.typography.titleMedium.copy(
        color = MaterialTheme.colorScheme.onSurface,
    )
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 17.sp,
        lineHeight = 25.sp,
        color = MaterialTheme.colorScheme.onSurface,
    )

    Column(modifier) {
        Step(
            number = "1",
            title = "开启开发者选项",
            body = "进入「设置 → 关于手机」，连续点击「版本号」7 次，按提示输入锁屏密码。",
            imageRes = R.drawable.first_run_step1_about_phone,
            imageDesc = "关于手机页面，版本号位置示意",
            titleStyle = titleStyle,
            bodyStyle = bodyStyle,
        )
        Step(
            number = "2",
            title = "找到开发者选项",
            body = "返回「设置 → 系统」，点开「开发者选项」，找到「选择模拟位置信息应用」。",
            imageRes = R.drawable.first_run_step2_developer_options,
            imageDesc = "开发者选项列表，含选择模拟位置信息应用",
            titleStyle = titleStyle,
            bodyStyle = bodyStyle,
        )
        Step(
            number = "3",
            title = "选择 Mock Location Lab",
            body = "点「选择模拟位置信息应用」，在弹窗中选择 Mock Location Lab。",
            imageRes = R.drawable.first_run_step3_mock_app_dialog,
            imageDesc = "选择模拟位置信息应用弹窗，已选中 Mock Location Lab",
            titleStyle = titleStyle,
            bodyStyle = bodyStyle,
        )
    }
}

@Composable
private fun Step(
    number: String,
    title: String,
    body: String,
    imageRes: Int,
    imageDesc: String,
    titleStyle: TextStyle,
    bodyStyle: TextStyle,
) {
    Text("步骤 $number：$title", style = titleStyle)
    Spacer(Modifier.height(8.dp))
    Text(body, style = bodyStyle)
    Spacer(Modifier.height(12.dp))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = imageDesc,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1080f / 2410f)
                .clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Fit,
        )
    }
    Spacer(Modifier.height(20.dp))
}
