package com.example.restourants.ui.auth

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun LoginScreen(
    viewModel: AuthViewModel = viewModel(),
    onGoRegister: () -> Unit,
    onGoMap: () -> Unit
) {
    //StateFlow definisan u AuthViewModel,
    //preuzima vrednost od mutableStateOf iz AuthViewModel i otkriva je spoljasnosti
    val state by viewModel.uiState.collectAsState()
    //Prati koje polje na ekranu ima fokus (kao kursor gde se nalazi)
    val focusManager = LocalFocusManager.current

    //Sa remember pravimo promenljivu prvi put kada se ekran otvori,
    // a na svaki refresh se pamti ono sto je upisano
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passVisible by remember { mutableStateOf(false) } //Vidljivost lozinke

    //Kada se neki user uloguje i ode sign in, ovim delom ga prebacuje odmah na mape
    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn) onGoMap()
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            //Ovo je modifier koji dogadjaje dodirom na ekranu
            //Klik van polja skida fokus
            .pointerInput(Unit) {
                detectTapGestures(onTap = { focusManager.clearFocus() })
            },
        color = MaterialTheme.colorScheme.background
    ){
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                //Scroll kad sadrzaj ne staje, imePadding podize formu iznad tastature
                .verticalScroll(rememberScrollState())
                .imePadding(),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "Restaurants",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Sign in to find new places",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = if (passVisible) VisualTransformation.None
                else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                //Mozemo da vidimo ili sakrijemo lozinku
                trailingIcon = {
                    IconButton(onClick = { passVisible = !passVisible }) {
                        Icon(
                            imageVector = if (passVisible) Icons.Filled.VisibilityOff
                            else Icons.Filled.Visibility,
                            contentDescription = if (passVisible) "Hide password" else "Show password"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.login(username, password)
                },
                //Dugme je onemoguceno dok traje poziv ka Firebase-u
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.isLoading) "Signing in..." else "Sign in")
            }
            state.error?.let { message ->
                Spacer(Modifier.height(8.dp))
                Text(text = message, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.clearError()
                    onGoRegister()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create account")
            }
        }
    }

}