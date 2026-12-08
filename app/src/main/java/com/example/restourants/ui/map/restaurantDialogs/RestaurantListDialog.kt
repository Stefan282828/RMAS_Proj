package com.example.restourants.ui.map.restaurantDialogs

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import com.example.restourants.data.model.Restaurant
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun RestaurantListDialog(
    restaurants: List<Restaurant>,
    onRestaurantClick: (Restaurant) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("All restaurants (${restaurants.size})") },
        text = {
            Column {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Name", Modifier.weight(2f), fontWeight = FontWeight.Bold)
                    Text("Type", Modifier.weight(1.5f), fontWeight = FontWeight.Bold)
                    Text("Rating", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                }
                HorizontalDivider()
                //Pravi skrolujucu listu
                LazyColumn(modifier = Modifier.heightIn(max = 350.dp)) {
                    items(restaurants) { r ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRestaurantClick(r) }
                                .padding(vertical = 6.dp)
                        ) {
                            Text(r.name, Modifier.weight(2f))
                            Text(r.type, Modifier.weight(1.5f))
                            Text("%.1f".format(r.avgRating), Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}