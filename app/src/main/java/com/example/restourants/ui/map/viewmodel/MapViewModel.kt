package com.example.restourants.ui.map.viewmodel

import androidx.lifecycle.*
import com.example.restourants.data.model.Restaurant
import com.example.restourants.data.model.RestaurantComment
import com.example.restourants.data.repository.RestaurantRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

val DEFAULT_RESTAURANT_TYPES = listOf(
    "Italian",
    "Fast Food",
    "BBQ",
    "Traditional",
)

enum class DateRange(val label: String) {
    ALL("All"), TODAY("Today"), LAST_7_DAYS("Last 7 days"), LAST_30_DAYS("Last 30 days")
}
data class RestaurantFilters(
    val query: String = "",
    val selectedTypes: Set<String> = emptySet(),
    val author: String? = null,
    val dateRange: DateRange = DateRange.ALL
)

data class RestaurantsUiState(
    val restaurants: List<Restaurant> = emptyList(),
    val filters: RestaurantFilters = RestaurantFilters(),
    val error: String? = null,
    val selectedRestaurantId: String? = null,
    val comments: List<RestaurantComment> = emptyList(),
    val myRating: Int? = null
)

class MapViewModel(
    private val repo: RestaurantRepository = RestaurantRepository()
) : ViewModel() {

    //Umesto da u ViewModel imamo  vise odvojenih StateFlow promenljivih, pakujemo ih u objekat RestaurantsUiState i RestaurantFilters
    private val _uiState = MutableStateFlow(RestaurantsUiState())
    val uiState: StateFlow<RestaurantsUiState> = _uiState.asStateFlow()

    //Odmah po kreiranju ViewModel-a pocinjemo da slusamo restaurant kolekciju
    init {
        viewModelScope.launch {
                //Prati promene restorana u realnom vremenu
                repo.observeRestaurants()
                    .catch { e ->
                        android.util.Log.e("MapViewModel", "Osluskivanje prekinuto: ${e.message}")
                    }
                    .collectLatest { list -> _uiState.update { it.copy(restaurants = list) } }
        }
    }

    fun addRestaurant(
        name: String,
        type: String,
        description: String,
        lat: Double,
        lng: Double,
        authorUid: String,
        authorUsername: String
    ) {
        viewModelScope.launch {
            try {
                repo.addRestaurant(name, type, description, lat, lng, authorUid, authorUsername)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }
    fun selectRestaurant(restaurantId: String?, myUid: String?) {
        _uiState.update { it.copy(selectedRestaurantId = restaurantId, comments = emptyList(), myRating = null) }
        if (restaurantId == null) return

        viewModelScope.launch {
            repo.observeComments(restaurantId).collect { list -> _uiState.update { it.copy(comments = list) } }
        }
        viewModelScope.launch {
            val rating = myUid?.let { repo.getMyRating(restaurantId, it) }
            _uiState.update { it.copy(myRating = rating) }
        }
    }

    fun rate(restaurantId: String, uid: String, value: Int) {
        viewModelScope.launch {
            try {
                repo.rateRestaurant(restaurantId, uid, value)
                _uiState.update { it.copy(myRating = value) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun addComment(restaurantId: String, uid: String, username: String, text: String) {
        viewModelScope.launch {
            try {
                repo.addComment(restaurantId, uid, username, text)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun setFilters(filters: RestaurantFilters) {
        _uiState.update { it.copy(filters = filters) }
    }
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    //Primenjujemo filtere nad listom restorana (tekst, autor, opseg datuma kreiranja)
    fun filteredRestaurants(): List<Restaurant> {
        val state = _uiState.value
        val f = state.filters
        val q = f.query.trim()
        val now = System.currentTimeMillis()

        return state.restaurants.filter { r ->
            val matchesQuery = q.isBlank() || r.name.contains(q, true)

            // Ako nijedan tip nije izabran, prolaze svi
            val matchesType = f.selectedTypes.isEmpty() || f.selectedTypes.any { it.equals(r.type, ignoreCase = true) }

            val matchesAuthor = f.author == null || r.authorUsername == f.author

            //Pretvaramo u milisekunde, da bi mogli da izracunamo filtriranje na osnovu datuma, ovako ne mozemo tekst da oduzimamo npr 1. decembar 2026.
            val createdInMilisec = r.createdAt?.toDate()?.time ?: 0L
            val matchesDate = when (f.dateRange) {
                //Zelimo sve restorane
                DateRange.ALL -> true
                DateRange.TODAY -> now - createdInMilisec <= 24 * 60 * 60 * 1000L
                DateRange.LAST_7_DAYS -> now - createdInMilisec <= 7 * 24 * 60 * 60 * 1000L
                DateRange.LAST_30_DAYS -> now - createdInMilisec <= 30 * 24 * 60 * 60 * 1000L
            }
            //Logicko I koristimo, tako da moraju sva 3 uslova biti ispunjena, a ako neki nije popunjen, stavili smo da automatski vrati true
            matchesQuery && matchesType && matchesAuthor && matchesDate
        }
    }


}