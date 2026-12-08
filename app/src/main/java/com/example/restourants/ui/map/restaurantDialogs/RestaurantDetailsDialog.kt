package com.example.restourants.ui.map.restaurantDialogs

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.restourants.data.model.Restaurant
import com.example.restourants.data.model.RestaurantComment

@Composable
fun RestaurantDetailsDialog(
    restaurant: Restaurant,
    comments: List<RestaurantComment>,
    myRating: Int?,
    onRate: (Int) -> Unit,
    onAddComment: (String) -> Unit,
    onDismiss: () -> Unit
){
    var commentText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(restaurant.name) },
        text = {
            Column {
                Text(restaurant.type)
                Spacer(Modifier.height(4.dp))
                Text(restaurant.description)
                Spacer(Modifier.height(4.dp))
                Text("Author: ${restaurant.authorUsername}")

                Spacer(Modifier.height(8.dp))

                Text("Average rating: ${"%.1f".format(restaurant.avgRating)} (${restaurant.ratingCount})")

                //Zvezdice za ocenjivanje restorana od 1 do 5
                Row {
                    for (i in 1..5) {
                        IconButton(onClick = { onRate(i) }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                //Ovde kazemo da bude zvezda
                                imageVector = if ((myRating
                                        ?: 0) >= i
                                ) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "Rate with $i"
                            )
                        }
                    }
                }

                myRating?.let {
                    Text(
                        "Your rating: $it",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text("Comments (${comments.size})", style = MaterialTheme.typography.titleSmall)

                //Prikaz komentara drugih korisnika
                Column(modifier = Modifier.heightIn(max = 150.dp)) {
                    //Uzimamo najvise 5 komentara iz Firestore-a
                    comments.take(5).forEach { c ->
                        Text(
                            "${c.authorUsername}: ${c.text}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }

                OutlinedTextField(
                    value = commentText, onValueChange = { commentText = it },
                    label = { Text("Add comment") }, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        //Dugme za dodavanje koemntara
        confirmButton = {
            TextButton(
                enabled = commentText.isNotBlank(),
                onClick = { onAddComment(commentText.trim()); commentText = "" }
            ) { Text("Send comment") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}