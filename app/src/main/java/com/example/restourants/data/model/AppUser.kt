package com.example.restourants.data.model

data class AppUser(
    val uid: String = "",
    val username: String = "",
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val points: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
