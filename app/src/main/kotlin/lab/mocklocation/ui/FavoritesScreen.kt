package lab.mocklocation.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import lab.mocklocation.core.Coordinates
import lab.mocklocation.core.Favorite
import lab.mocklocation.core.FavoriteAddOutcome
import lab.mocklocation.core.Favorites

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    favorites: List<Favorite>,
    currentTarget: Coordinates?,
    onAdd: (String) -> FavoriteAddOutcome,
    onSelect: (Coordinates) -> Unit,
    onDelete: (Coordinates) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var nameInput by rememberSaveable { mutableStateOf("") }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("收藏地址") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回地图")
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
        ) {
            Text("当前目标: ${currentTarget?.toString() ?: "未选择"}")
            Text("已收藏 ${favorites.size}/${Favorites.MAX_SIZE}")
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { showAddDialog = true },
                enabled = currentTarget != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("收藏当前地址")
            }
            if (currentTarget == null) {
                Text("请先在地图或输入框中选择目标")
            }
            Spacer(Modifier.height(12.dp))

            if (favorites.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("暂无收藏地址")
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(
                        items = favorites,
                        key = {
                            "${it.coordinates.latitude.toRawBits()}:${it.coordinates.longitude.toRawBits()}"
                        },
                    ) { favorite ->
                        ListItem(
                            modifier = Modifier.clickable { onSelect(favorite.coordinates) },
                            headlineContent = { Text(favorite.displayName) },
                            supportingContent = if (favorite.customName != null) {
                                { Text(favorite.coordinates.toString()) }
                            } else {
                                null
                            },
                            trailingContent = {
                                IconButton(onClick = { onDelete(favorite.coordinates) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "删除 ${favorite.displayName}",
                                    )
                                }
                            },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (showAddDialog && currentTarget != null) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("收藏当前地址") },
            text = {
                Column {
                    Text(currentTarget.toString())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("名称（可选）") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val outcome = onAdd(nameInput)
                        showAddDialog = false
                        val message = when (outcome) {
                            FavoriteAddOutcome.ADDED -> {
                                nameInput = ""
                                "已收藏"
                            }
                            FavoriteAddOutcome.NO_TARGET -> "请先选择当前目标"
                            FavoriteAddOutcome.DUPLICATE -> "该地址已收藏"
                            FavoriteAddOutcome.FULL -> "最多收藏 10 个地址，请先删除"
                        }
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    },
                ) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("取消") }
            },
        )
    }
}
