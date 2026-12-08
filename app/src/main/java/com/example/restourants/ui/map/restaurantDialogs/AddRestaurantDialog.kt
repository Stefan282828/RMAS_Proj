package com.example.restourants.ui.map.restaurantDialogs

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.restourants.ui.map.viewmodel.DEFAULT_RESTAURANT_TYPES

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddRestaurantDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: String, description: String) -> Unit
){
    var name by remember { mutableStateOf("") }
    var availableTypes by remember { mutableStateOf(DEFAULT_RESTAURANT_TYPES) }
    var selectedType by remember { mutableStateOf(DEFAULT_RESTAURANT_TYPES.first()) }
    var isAddingCustomType by remember { mutableStateOf(false) }
    var customTypeInput by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        //Zatvaramo dijalog bez klika na dugme, kada tapnemo pored njega
        onDismissRequest = onDismiss,
        title = { Text("Add restaurant") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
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
                    availableTypes.forEach { type ->
                        FilterChip(
                            selected = selectedType.equals(type, ignoreCase = true),
                            onClick = { selectedType = type },
                            label = { Text(type) }
                        )
                    }

                    AssistChip(
                        onClick = { isAddingCustomType = !isAddingCustomType },
                        label = { Text(if (isAddingCustomType) "Cancel" else "+ Add new type") }
                    )
                }

                if (isAddingCustomType) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = customTypeInput,
                            onValueChange = { customTypeInput = it },
                            label = { Text("New type") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val trimmed = customTypeInput.trim()
                                if (trimmed.isNotBlank()) {
                                    if (availableTypes.none { it.equals(trimmed, ignoreCase = true) }) {
                                        availableTypes = availableTypes + trimmed
                                    }
                                    selectedType = trimmed
                                    customTypeInput = ""
                                    isAddingCustomType = false
                                }
                            }
                        ) {
                            Text("Add")
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && selectedType.isNotBlank(),
                onClick = { onConfirm(name.trim(), selectedType.trim(), description.trim()) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}