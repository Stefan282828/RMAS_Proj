package com.example.restourants.ui.map.restaurantDialogs

import android.location.Location
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import com.example.restourants.ui.map.viewmodel.RestaurantFilters
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.restourants.data.model.Restaurant
import com.example.restourants.ui.map.viewmodel.DEFAULT_RESTAURANT_TYPES
import com.example.restourants.ui.map.viewmodel.DateRange


@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RestaurantFiltersDialog(
    restaurants: List<Restaurant>,
    currentFilters: RestaurantFilters,
    authors: List<String>,
    userLat: Double?,
    userLng: Double?,
    onApply: (RestaurantFilters) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
){
    var query by remember { mutableStateOf(currentFilters.query) }
    var selectedTypes by remember { mutableStateOf(currentFilters.selectedTypes) }
    var radiusKm by remember { mutableStateOf(currentFilters.radiusKm) }
    var author by remember { mutableStateOf(currentFilters.author) }
    var dateRange by remember { mutableStateOf(currentFilters.dateRange) }
    var authorMenuExpanded by remember { mutableStateOf(false) }
    var dateMenuExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Spajamo podrazumevane tipove i sve prilagodjene tipove iz baze bez duplikata
    val allTypes = remember(restaurants) {
        (DEFAULT_RESTAURANT_TYPES + restaurants.map { it.type.trim() }.filter { it.isNotBlank() })
            .distinctBy { it.lowercase() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filters") },
        text = {
            //Dodat verticalScroll da tastatura ne sakrije poruku o gresci na dnu, kada filtriranje ne prodje
            Column (modifier = Modifier.verticalScroll(rememberScrollState())){
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search (name, type)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Restaurant type",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    allTypes.forEach { type ->
                        val isSelected = selectedTypes.any { it.equals(type, ignoreCase = true) }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTypes = if (isSelected) {
                                    selectedTypes.filterNot { it.equals(type, ignoreCase = true) }.toSet()
                                } else {
                                    selectedTypes + type
                                }
                            },
                            label = { Text(type) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                ExposedDropdownMenuBox(
                    expanded = authorMenuExpanded,
                    onExpandedChange = { authorMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = author ?: "All authors",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Author") },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = authorMenuExpanded,
                        onDismissRequest = { authorMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All authors") },
                            onClick = { author = null; authorMenuExpanded = false }
                        )
                        authors.forEach { a ->
                            DropdownMenuItem(
                                text = { Text(a) },
                                onClick = { author = a; authorMenuExpanded = false }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                ExposedDropdownMenuBox(
                    expanded = dateMenuExpanded,
                    onExpandedChange = { dateMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = dateRange.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Time of creation") },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = dateMenuExpanded,
                        onDismissRequest = { dateMenuExpanded = false }
                    ) {
                        DateRange.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = { dateRange = option; dateMenuExpanded = false }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                //Radijus se moze birati samo ako znamo trenutnu lokaciju korisnika
                RadiusDropdown(
                    selectedRadiusKm = radiusKm,
                    onRadiusSelected = { radiusKm = it }
                )
                if (userLat == null || userLng == null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Location not available",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                errorMessage?.let { msg ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val trimmedQuery = query.trim()
                val selectedRadius = radiusKm
                val distanceResults = FloatArray(1)
                val now = System.currentTimeMillis()
                val dayInMillis = 24 * 60 * 60 * 1000L
                val hasMatchingRestaurant = restaurants.any { restaurant ->
                    //Vraca true ako je polje za pretragu prazno, ili ako nalazi ime restorana, a moze i samo deo imena, jer koristimo contains
                    val matchesSearchQuery = trimmedQuery.isBlank() || restaurant.name.contains(trimmedQuery, true)
                    val matchesType = selectedTypes.isEmpty() || selectedTypes.any { it.equals(restaurant.type, ignoreCase = true) }
                    //Vraca true ako nije izabran user koji dodaje restoran, ili ako je pronadjen
                    val matchesAuthor = author == null || restaurant.authorUsername == author

                    val createdAtMillis = restaurant.createdAt?.toDate()?.time ?: 0L
                    val elapsedMillis = now - createdAtMillis
                    val matchesDateRange = when (dateRange) {
                        DateRange.ALL -> true
                        DateRange.TODAY -> elapsedMillis <= dayInMillis
                        DateRange.LAST_7_DAYS -> elapsedMillis <= 7 * dayInMillis
                        DateRange.LAST_30_DAYS -> elapsedMillis <= 30 * dayInMillis
                    }

                    val matchesRadius = selectedRadius == null || userLat == null || userLng == null || run {
                        Location.distanceBetween(userLat, userLng, restaurant.lat, restaurant.lng, distanceResults)
                        (distanceResults[0] / 1000f) <= selectedRadius
                    }

                    matchesSearchQuery && matchesType && matchesAuthor && matchesDateRange && matchesRadius
                }

                if (!hasMatchingRestaurant) {
                    errorMessage = when {
                        trimmedQuery.isNotBlank() -> "No restaurant with that name"
                        author != null -> "No restaurant added by that user"
                        selectedRadius != null -> "No restaurants within $selectedRadius km"
                        else -> "No restaurants found for selected period"
                    }
                } else {
                    errorMessage = null
                    onApply(RestaurantFilters(trimmedQuery, selectedTypes, author, dateRange, selectedRadius))
                }
            }) { Text("Search") }
        },
        dismissButton = {
            TextButton(onClick = { onClear(); onDismiss() }) { Text("Reset") }
        }
    )


}