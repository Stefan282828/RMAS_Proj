package com.example.restourants.data.model

import com.google.firebase.Timestamp

data class RestaurantComment(
    val id: String = "",
    val authorUid: String = "",
    val authorUsername: String = "",
    val text: String = "",
    val createdAt: Timestamp? = null
)