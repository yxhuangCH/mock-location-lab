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
import androidx.compose.foundation.layout.safeDrawingPadding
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
    var isMockApp by remember { mutableStateOf(checker.isMockLocationApp()) }
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (!hasLocationPermission) permissionDenied = true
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

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (!hasLocationPermission || !isMockApp) {
            OnboardingScreen(
                hasLocationPermission = hasLocationPermission,
                isMockApp = isMockApp,
                onRequestPermissions = requestPermissions,
                onOpenDeveloperSettings = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                    }
                },
                onOpenAppSettings = if (permissionDenied) {
                    {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            ),
                        )
                    }
                } else {
                    null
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
