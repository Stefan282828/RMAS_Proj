package com.example.restourants.ui.auth

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import com.example.restourants.data.model.AppUser
import com.example.restourants.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

//Immutable nepromenljivo stanje, samo ga ViewModel moze menjati
data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isLoggedIn: Boolean = false,
    val currentUser: AppUser? = null
)

class AuthViewModel(
    //Kominikacija sa Firebaseom
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    //MutableStateFlow ViewModel koristi za promenu unutrasnjeg stanja
    private val state = MutableStateFlow(AuthUiState(isLoggedIn = authRepository.isLoggedIn()))

    //StateFlow uzima vrednost od MutableStateFlow i View samo cita
    val uiState: StateFlow<AuthUiState> = state.asStateFlow()

    //Kada se kreira nova instanca ove klase, npr kada iz LoginScrena predjemo na Mapu, MapScreen je u konstruktoru pravi
    //ta nova instanca zna da smo ulogavni, ali nema podatke, zato imamo ovaj blok povlaci odmah AppUsera iz Firestorea
    init {
        if (authRepository.isLoggedIn()) {
            loadProfile()
        }
    }

    fun register(
        context: Context,
        username: String,
        email: String,
        password: String,
        firstName: String,
        lastName: String,
        phone: String,
        imageUri: Uri
    ) {
        //korutina koja je vezana za zivotni vek ViewModela, launch pokrece asinhroni blok
        viewModelScope.launch {
            state.update { it.copy(isLoading = true, error = null) }
            try{
                authRepository.register(
                    context = context.applicationContext,
                    usernameRaw = username,
                    emailRaw = email,
                    password = password,
                    firstName = firstName,
                    lastName = lastName,
                    phone = phone,
                    imageUri = imageUri
                )
                state.update { it.copy(isLoading = false, isLoggedIn = true) }
                loadProfile()
            } catch (e: Exception) {
                state.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            state.update { it.copy(isLoading = true, error = null) }
            try {
                authRepository.login(username, password)
                state.update { it.copy(isLoading = false, isLoggedIn = true) }
                loadProfile()
            } catch (e: Exception) {
                state.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun logout() {
        authRepository.logout()
        state.update { AuthUiState(isLoggedIn = false) }
    }

    fun clearError() {
        state.update { it.copy(error = null) }
    }

    private fun loadProfile() {
        viewModelScope.launch {
            val profile = authRepository.getMyProfile()
            state.update { it.copy(currentUser = profile) }
        }
    }
}
