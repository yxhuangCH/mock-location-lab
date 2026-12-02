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
import lab.mocklocation.core.Favorite
import lab.mocklocation.core.FavoriteAddOutcome
import lab.mocklocation.core.Favorites
import lab.mocklocation.core.InjectionState
import lab.mocklocation.core.InjectionStateStore
import lab.mocklocation.core.ServiceCommand
import lab.mocklocation.inject.FavoritesStore
import lab.mocklocation.inject.ServiceIntents
import lab.mocklocation.inject.TargetStore

data class UiState(
    val injection: InjectionState = InjectionState.Idle,
    val target: Coordinates? = null,
    val inputText: String = "23.118869, 113.320643",
    val inputError: String? = null,
    val favorites: List<Favorite> = emptyList(),
    val guideCompleted: Boolean = false,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val targetStore = TargetStore(app)
    private val favoritesStore = FavoritesStore(app)
    private val firstRunStore = FirstRunStore(app)
    private val _ui = MutableStateFlow(
        UiState(
            target = targetStore.load(),
            favorites = favoritesStore.load(),
            guideCompleted = firstRunStore.isGuideCompleted(),
        ),
    )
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

    fun addFavorite(rawName: String): FavoriteAddOutcome {
        val result = Favorites.add(_ui.value.favorites, _ui.value.target, rawName)
        if (result.outcome == FavoriteAddOutcome.ADDED) {
            favoritesStore.save(result.items)
            _ui.update { it.copy(favorites = result.items) }
        }
        return result.outcome
    }

    fun removeFavorite(coordinates: Coordinates) {
        val updated = Favorites.remove(_ui.value.favorites, coordinates)
        if (updated != _ui.value.favorites) {
            favoritesStore.save(updated)
            _ui.update { it.copy(favorites = updated) }
        }
    }

    fun select(coords: Coordinates) {
        targetStore.save(coords)
        _ui.update { it.copy(target = coords) }
        if (_ui.value.injection is InjectionState.Injecting) {
            send(ServiceCommand.Update(coords))
        }
    }

    fun completeGuide() {
        firstRunStore.markGuideCompleted()
        _ui.update { it.copy(guideCompleted = true) }
    }

    fun onStart() = send(ServiceCommand.Start)

    fun onStop() = send(ServiceCommand.Stop)

    private fun send(command: ServiceCommand) {
        val intent = ServiceIntents.intentFor(getApplication(), command)
        runCatching { getApplication<Application>().startForegroundService(intent) }
    }
}
