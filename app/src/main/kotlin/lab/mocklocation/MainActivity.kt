package lab.mocklocation

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import lab.mocklocation.check.MockLocationChecker
import lab.mocklocation.check.hasFineLocationPermission
import lab.mocklocation.ui.AppTheme
import lab.mocklocation.ui.ControlPanel
import lab.mocklocation.ui.FavoritesScreen
import lab.mocklocation.ui.FirstRunGuideScreen
import lab.mocklocation.ui.MainViewModel
import lab.mocklocation.ui.MapScreen
import lab.mocklocation.ui.OnboardingScreen
import org.osmdroid.config.Configuration

private enum class AppDestination {
    MAP,
    FAVORITES,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // osmdroid 要求设置 User-Agent(瓦片使用政策)
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = packageName
        setContent { AppTheme { MainScreen() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: MainViewModel = viewModel()) {
    val ui by vm.ui.collectAsState()
    val context = LocalContext.current
    val checker = remember { MockLocationChecker(context.applicationContext) }
    var hasLocationPermission by remember { mutableStateOf(hasFineLocationPermission(context)) }
    var isMockApp by remember { mutableStateOf(checker.isMockLocationApp()) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }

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

    val openDeveloperSettings = {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        }
        Unit
    }

    val openAppSettings = {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ),
        )
    }

    LaunchedEffect(ui.guideCompleted) {
        if (ui.guideCompleted && !hasFineLocationPermission(context)) requestPermissions()
    }

    LifecycleResumeEffect(Unit) {
        isMockApp = checker.isMockLocationApp()
        hasLocationPermission = hasFineLocationPermission(context)
        onPauseOrDispose { }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (!ui.guideCompleted) {
            FirstRunGuideScreen(
                hasLocationPermission = hasLocationPermission,
                isMockApp = isMockApp,
                onRequestPermissions = requestPermissions,
                onOpenDeveloperSettings = openDeveloperSettings,
                onOpenAppSettings = if (permissionDenied) openAppSettings else null,
                onSkip = vm::completeGuide,
                onFinish = {
                    if (hasLocationPermission && isMockApp) vm.completeGuide()
                },
            )
        } else if (!hasLocationPermission || !isMockApp) {
            OnboardingScreen(
                hasLocationPermission = hasLocationPermission,
                isMockApp = isMockApp,
                onRequestPermissions = requestPermissions,
                onOpenDeveloperSettings = openDeveloperSettings,
                onOpenAppSettings = if (permissionDenied) openAppSettings else null,
            )
        } else {
            var destination by rememberSaveable { mutableStateOf(AppDestination.MAP) }
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()

            BackHandler(enabled = drawerState.isOpen || destination != AppDestination.MAP) {
                if (drawerState.isOpen) {
                    scope.launch { drawerState.close() }
                } else {
                    destination = AppDestination.MAP
                }
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = drawerState.isOpen || destination != AppDestination.MAP,
                drawerContent = {
                    ModalDrawerSheet {
                        Spacer(Modifier.height(12.dp))
                        NavigationDrawerItem(
                            label = { Text("地图") },
                            selected = destination == AppDestination.MAP,
                            onClick = {
                                destination = AppDestination.MAP
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        NavigationDrawerItem(
                            label = { Text("收藏地址") },
                            selected = destination == AppDestination.FAVORITES,
                            onClick = {
                                destination = AppDestination.FAVORITES
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                },
            ) {
                when (destination) {
                    AppDestination.MAP -> Scaffold(
                        topBar = {
                            TopAppBar(
                                title = { Text("Mock Location Lab") },
                                navigationIcon = {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(Icons.Filled.Menu, contentDescription = "打开导航菜单")
                                    }
                                },
                                windowInsets = WindowInsets(0, 0, 0, 0),
                            )
                        },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    ) { padding ->
                        Column(Modifier.fillMaxSize().padding(padding)) {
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

                    AppDestination.FAVORITES -> FavoritesScreen(
                        favorites = ui.favorites,
                        currentTarget = ui.target,
                        onAdd = vm::addFavorite,
                        onSelect = { coordinates ->
                            vm.select(coordinates)
                            destination = AppDestination.MAP
                        },
                        onDelete = vm::removeFavorite,
                        onBack = { destination = AppDestination.MAP },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}
