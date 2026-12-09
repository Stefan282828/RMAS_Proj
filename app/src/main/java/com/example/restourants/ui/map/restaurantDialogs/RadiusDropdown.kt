package com.example.restourants.ui.map.restaurantDialogs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadiusDropdown(
    selectedRadiusKm: Int?,
    onRadiusSelected: (Int?) -> Unit
){
    //Stanje koje odredjuje da li je dropdown otvoren
    var expanded by remember { mutableStateOf(false) }

    //Ponudjene opcije za radius filter, null znaci "bez ogranicenja"
    val options: List<Pair<Int?, String>> = listOf(
        null to "No limit",
        1 to "1 km",
        3 to "3 km",
        5 to "5 km",
        10 to "10 km"
    )

    //options cuva listu parova za broj kilometra kao first i tekst za prikaz (1km) kao second
    val currentLabel = options.first { it.first == selectedRadiusKm }.second

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = currentLabel, onValueChange = {}, readOnly = true,
            label = { Text("Radius from my location") },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    //Slanje nove vrednosti parent-u i zatvaranje menija
                    onClick = { onRadiusSelected(value); expanded = false }
                )
            }
        }
    }
}