package com.example.restourants.ui.map.restaurantDialogs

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
import com.example.restourants.ui.map.viewmodel.DateRange


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantFiltersDialog(
    restaurants: List<Restaurant>,
    currentFilters: RestaurantFilters,
    authors: List<String>,
    onApply: (RestaurantFilters) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
){
    var query by remember { mutableStateOf(currentFilters.query) }
    var author by remember { mutableStateOf(currentFilters.author) }
    var dateRange by remember { mutableStateOf(currentFilters.dateRange) }
    var authorMenuExpanded by remember { mutableStateOf(false) }
    var dateMenuExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filters") },
        text = {
            //Dodat verticalScroll da tastatura ne sakrije poruku o gresci na dnu, kada filtriranje ne prodje
            Column (modifier = Modifier.verticalScroll(rememberScrollState())){
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    label = { Text("Search (name, type)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                ExposedDropdownMenuBox(expanded = authorMenuExpanded, onExpandedChange = { authorMenuExpanded = it }) {
                    OutlinedTextField(
                        value = author ?: "All authors", onValueChange = {}, readOnly = true,
                        label = { Text("Author") }, modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = authorMenuExpanded, onDismissRequest = { authorMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text("All authors") }, onClick = { author = null; authorMenuExpanded = false })
                        authors.forEach { a ->
                            DropdownMenuItem(text = { Text(a) }, onClick = { author = a; authorMenuExpanded = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                ExposedDropdownMenuBox(expanded = dateMenuExpanded, onExpandedChange = { dateMenuExpanded = it }) {
                    OutlinedTextField(
                        value = dateRange.label, onValueChange = {}, readOnly = true,
                        label = { Text("Time of creation") }, modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = dateMenuExpanded, onDismissRequest = { dateMenuExpanded = false }) {
                        DateRange.entries.forEach { option ->
                            DropdownMenuItem(text = { Text(option.label) }, onClick = { dateRange = option; dateMenuExpanded = false })
                        }
                    }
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
                val now = System.currentTimeMillis()
                val hasMatch = restaurants.any { r ->
                    //Vraca true ako je polje za pretragu prazno, ili ako nalazi ime restorana, a moze i samo deo imena, jer koristimo contains
                    val matchesSearchQuery = trimmedQuery.isBlank() || r.name.contains(trimmedQuery, true)
                    //Vraca true ako nije izabran user koji dodaje restoran, ili ako je pronadjen
                    val matchesAuthor = author == null || r.authorUsername == author
                    val created = r.createdAt?.toDate()?.time ?: 0L
                    val elapsedMillis = when (dateRange) {
                        DateRange.ALL -> true
                        DateRange.TODAY -> now - created <= 24 * 60 * 60 * 1000L
                        DateRange.LAST_7_DAYS -> now - created <= 7 * 24 * 60 * 60 * 1000L
                        DateRange.LAST_30_DAYS -> now - created <= 30 * 24 * 60 * 60 * 1000L
                    }
                    matchesSearchQuery && matchesAuthor && elapsedMillis
                }

                if (!hasMatch) {
                    errorMessage = when {
                        trimmedQuery.isNotBlank() -> "No restaurant with that name"
                        author != null -> "No restaurant added by that user"
                        else -> "No restaurants found for selected period"
                    }
                } else {
                    errorMessage = null
                    onApply(RestaurantFilters(trimmedQuery, author, dateRange))
                }
            }) { Text("Search") }
        },
        dismissButton = {
            TextButton(onClick = { onClear(); onDismiss() }) { Text("Reset") }
        }
    )


}