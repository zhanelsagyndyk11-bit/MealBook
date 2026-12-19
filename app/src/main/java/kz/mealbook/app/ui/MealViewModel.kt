package kz.mealbook.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kz.mealbook.app.data.MealRepository
import kz.mealbook.app.domain.*

data class UiState(
    val query: String = "chicken",
    val results: List<Meal> = emptyList(),
    val loading: Boolean = false,
    val notice: String? = null,
    val selected: Meal? = null,
    val detailLoading: Boolean = false,
    val detailError: String? = null,
)

class MealViewModel(private val repository: MealRepository) : ViewModel() {
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()
    val saved =
        repository.saved.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val shopping =
        saved
            .map(ShoppingGenerator::generate)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val checks =
        repository.checks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    private var searchJob: Job? = null
    private var detailJob: Job? = null

    init {
        search()
    }

    fun query(value: String) {
        _state.update { it.copy(query = value) }
    }

    fun search() {
        val q = normalizeIngredient(_state.value.query)
        searchJob?.cancel()
        if (q.isBlank()) {
            _state.update {
                it.copy(
                    loading = false,
                    results = emptyList(),
                    notice = "Ингредиент атауын енгізіңіз.",
                )
            }
            return
        }
        searchJob =
            viewModelScope.launch {
                _state.update { it.copy(loading = true, notice = null, results = emptyList()) }
                try {
                    val local = repository.cached(q)
                    _state.update { it.copy(results = local) }
                    val result = repository.search(q)
                    _state.update {
                        it.copy(
                            results = result.meals,
                            loading = false,
                            notice =
                                result.notice
                                    ?: if (result.meals.isEmpty()) "Рецепт табылмады." else null,
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.update { it.copy(loading = false, notice = "Деректерді жүктеу қатесі.") }
                }
            }
    }

    fun open(meal: Meal) {
        detailJob?.cancel()
        _state.update { it.copy(selected = meal, detailLoading = true, detailError = null) }
        detailJob =
            viewModelScope.launch {
                try {
                    val full =
                        if (meal.id.startsWith("local-")) meal else repository.detail(meal.id)
                    _state.update { it.copy(selected = full, detailLoading = false) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.update {
                        it.copy(
                            detailLoading = false,
                            detailError = "Толық рецепт жүктелмеді. Интернетті тексеріңіз.",
                        )
                    }
                }
            }
    }

    fun close() {
        detailJob?.cancel()
        _state.update { it.copy(selected = null, detailLoading = false, detailError = null) }
    }

    fun save(meal: Meal, enabled: Boolean) = action { repository.save(meal, enabled) }

    fun check(key: String, enabled: Boolean) = action { repository.setChecked(key, enabled) }

    fun clearChecks() = action { repository.clearChecks() }

    private fun action(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(notice = "Сақтау қатесі. Қайталап көріңіз.") }
            }
        }
    }
}
