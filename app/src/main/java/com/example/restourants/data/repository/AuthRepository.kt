package com.example.restourants.data.repository
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Patterns
import com.example.restourants.data.model.AppUser
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.lang.IllegalStateException

class AuthRepository(
    //FirebaseAuth sluzi za login, register i logout korisnika
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    // Firestore sluzi za cuvanje dodatnih podataka o korisniku (kao i sliku) i restoranima
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun isLoggedIn(): Boolean = auth.currentUser != null
    fun currentUid(): String? = auth.currentUser?.uid
    fun logout() = auth.signOut()

    suspend fun login(username: String, password: String) {
        if (username.isBlank()) throw Exception("Enter your username")
        if (password.isBlank()) throw Exception("Enter your password")

        //Proveravamo username u firestore i ako postoji, uzimamo email korisnika sa tim username-om
        val existingUsername = db.collection("users").whereEqualTo("username", username).limit(1).get().await()
        if (existingUsername.isEmpty) {
            throw Exception("No account found with this username.")
        }
        val email = existingUsername.documents.first().getString("email")
            ?: throw Exception("No email found")

        try {
            auth.signInWithEmailAndPassword(email, password).await()
        } catch (e: FirebaseAuthInvalidUserException) {
            //Email ne postoji u Firebase Authentication
            throw Exception("No account found with this email, you have to register first")
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            //Lozinka je pogresna ili je email u losem formatu za Firebase
            throw Exception("Wrong password.")
        }
    }

    suspend fun register(
        context: Context,
        usernameRaw: String,
        emailRaw: String,
        password: String,
        firstName: String,
        lastName: String,
        phone: String,
        imageUri: Uri
    ){
        val username = usernameRaw.trim().lowercase()
        val email = emailRaw.trim()

        if (firstName.trim().isBlank()) throw Exception("Enter your first name")
        if (lastName.trim().isBlank()) throw Exception("Enter your last name")
        if (email.isBlank()) throw Exception("Enter your email")
        if (password.length < 6) throw Exception("Password must be at least 6 characters")

        val takenUsername = db.collection("users").whereEqualTo("username", username).limit(1).get().await()
        if (!takenUsername.isEmpty) throw Exception("This username is already taken.")

        val photoBase64 = uriToBase64(context, imageUri)

        //Kreiranje auth naloga(korisnika) u Firebase Authentication
        val result = try {
            auth.createUserWithEmailAndPassword(email, password).await()
        } catch (e: FirebaseAuthUserCollisionException) {
            throw Exception("An account with this email already exists")
        } catch (e: FirebaseAuthWeakPasswordException) {
            throw Exception("Password is too weak")
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            throw Exception("Enter a valid email address")
        }

        val user = result.user ?: throw IllegalStateException("Registration failed, try again.")

        try {
            val userProfile = AppUser(
                uid = user.uid,
                email = email,
                username = username,
                firstName = firstName,
                lastName = lastName,
                phone = phone,
                photoUrl = photoBase64,
                points = 0
            )
            //Dodavanje profila u Firestore bazu
            db.collection("users").document(user.uid).set(userProfile).await()
        } catch (e: Exception) {
            user.delete().await()
            throw e
        }
    }

    private suspend fun uriToBase64(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        //contentResolver otvara stream bajtova sa adrese slike
        val pictureInBytes = context.contentResolver.openInputStream(uri)
            ?: throw Exception("Cannot open selected image")

        //prevodimo te bajtove u Bitmap sa BitmapFactory
        val originalBitmap = pictureInBytes.use { BitmapFactory.decodeStream(it) }
            ?: throw Exception("Failed to decode selected image")

        //max stranica za nas kruzni avatar
        val maxSize = 256
        val ratio = minOf(
            maxSize.toFloat() / originalBitmap.width,
            maxSize.toFloat() / originalBitmap.height,
            1f
        )
        val width = (originalBitmap.width * ratio).toInt()
        val height = (originalBitmap.height * ratio).toInt()
        //generise novu i manju sliku
        val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, width, height, true)

        val outputStream = ByteArrayOutputStream()
        //smanjeni Bitmap se pakuje u JPEG formatu, 75% kvaliteta i upisuje u bafer i tako se slici smanjuju MB
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        //prevodimo bajtove u karaktere Base64
        val base64 = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
        //ovaj prefiks pretvara tekst u URI format
        "data:image/jpeg;base64,$base64"
    }

    //Dobijamo profil ulogovanog usera iz Firestora, a sa toObject(AppUser::class.java) pretvaramo Firestore dokument u AppUser objekat
    suspend fun getMyProfile(): AppUser? {
        val uid = currentUid() ?: return null
        return db.collection("users").document(uid).get().await().toObject(AppUser::class.java)
    }

    private fun isValidUsername(username: String): Boolean =
        Regex("^[a-zA-Z0-9._]{3,20}$").matches(username)
}