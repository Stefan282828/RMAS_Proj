package com.example.restourants.data.model

import com.google.firebase.Timestamp

data class Restaurant(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    val description: String = "",
    val priceRange: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val authorUid: String = "",
    val authorUsername: String = "",
    val createdAt: Timestamp? = null,
    val lastInteractionAt: Timestamp? = null,
    val avgRating: Double = 0.0,
    val ratingCount: Int = 0
)