package com.example.restourants.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    //Upisuje se trenutna lokacija korisnika i vreme azuriranja u njegov profil
    suspend fun updateLocation(uid: String, lat: Double, lng: Double) {
        db.collection("users").document(uid).update(
            mapOf("lat" to lat, "lng" to lng, "updatedAt" to FieldValue.serverTimestamp())).await()
    }
}