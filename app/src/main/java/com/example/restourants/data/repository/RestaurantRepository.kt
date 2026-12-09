package com.example.restourants.data.repository

import com.example.restourants.data.model.Restaurant
import com.example.restourants.data.model.RestaurantComment
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class RestaurantRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    // Firestore da znamo koji je korisnik prijavljen
    private val authRepo: AuthRepository = AuthRepository()
) {
    private val usersRef = db.collection("users")

    //Uzivo prati sve restorane, kada se promeni nesto u firestore, automatski salje novu azuriranu listu
    fun observeRestaurants(): Flow<List<Restaurant>> = callbackFlow {
        val listener = db.collection("restaurants")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            //Real time listener Firestora, pozove se svaki put kada se nesto promeni u
            //kolekciji restaurants
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Restaurant::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    //Dodaje restoran na trenutnoj lokaciji korisnika i daje mu poene
    suspend fun addRestaurant(
        name: String,
        type: String,
        description: String,
        lat: Double,
        lng: Double,
        authorUid: String,
        authorUsername: String
    ) {
        val newDoc = db.collection("restaurants").document()
        val restaurant = Restaurant(
            id = newDoc.id,
            name = name,
            type = type,
            description = description,
            lat = lat,
            lng = lng,
            authorUid = authorUid,
            authorUsername = authorUsername,
            createdAt = Timestamp.now(),
            lastInteractionAt = Timestamp.now()
        )
        newDoc.set(restaurant).await()
        addPoints(authorUid, 10)
    }

    //Posmatra podkolekciju komentare kada kliknemo na neki restoran i vraca listu komentara za njega, ViewModel tada
    fun observeComments(restaurantId: String): Flow<List<RestaurantComment>> = callbackFlow {
        val listener = db.collection("restaurants").document(restaurantId).collection("comments")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                //Prolazi kroz sve dokumente iz baze, pretvara svaki u Kotlin objekat RestaurantComment
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(RestaurantComment::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun addComment(
        restaurantId: String,
        uid: String,
        username: String,
        text: String)
    {
        val commentDoc = db.collection("restaurants").document(restaurantId).collection("comments").document()
        commentDoc.set(
            RestaurantComment(commentDoc.id, uid, username, text, Timestamp.now())
        ).await()
        db.collection("restaurants").document(restaurantId).update("lastInteractionAt", Timestamp.now()).await()
        addPoints(uid, 2)
    }

    //Upisujemo ocenu i preracunava se prosek
    suspend fun rateRestaurant(restaurantId: String, uid: String, value: Int) {
        val restaurantRef = db.collection("restaurants").document(restaurantId)
        val ratingRef = restaurantRef.collection("ratings").document(uid)

        //Pokrecemo transakciju, jer ako 2 korisnika u isto vreme daju rating istom restoranu, ponovo se pokrece za drugog korisnika sa novim podacima
        val isNewRating = db.runTransaction { tx ->
            val restaurant = tx.get(restaurantRef)
            val rating = tx.get(ratingRef)

            val oldCount = restaurant.getLong("ratingCount") ?: 0L
            val oldAvg = restaurant.getDouble("avgRating") ?: 0.0
            val alreadyRated = rating.exists()
            val oldValue = rating.getLong("value")?.toInt() ?: 0

            val newCount: Long
            val newAvg: Double
            //Ako korisnik menja postojeću ocenu onda je newCount isti kao stari, nije se povecalo,
            if (alreadyRated) {
                newCount = oldCount
                //Iz zbira svih dosadasnjih ocena oduzima se stara ocena i dodaje nova i sve deli sa oldCount
                newAvg = if (oldCount > 0) ((oldAvg * oldCount) - oldValue + value) / oldCount else value.toDouble()
            } else {
                newCount = oldCount + 1
                newAvg = ((oldAvg * oldCount) + value) / newCount
            }

            tx.set(ratingRef, mapOf("value" to value, "updatedAt" to Timestamp.now()))
            tx.update(restaurantRef, mapOf("avgRating" to newAvg, "ratingCount" to newCount, "lastInteractionAt" to Timestamp.now()))
            !alreadyRated
        }.await()

        //Poeni se daju samo prvi put, ne pri izmeni postojece ocene
        if (isNewRating) addPoints(uid, 3)
    }
    suspend fun getMyRating(restaurantId: String, uid: String): Int? {
        val doc = db.collection("restaurants").document(restaurantId).collection("ratings").document(uid).get().await()
        return if (doc.exists()) doc.getLong("value")?.toInt() else null
    }

    private suspend fun addPoints(uid: String, amount: Int) {
        usersRef.document(uid).update("points", FieldValue.increment(amount.toLong())).await()
    }

}