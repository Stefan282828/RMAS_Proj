package com.example.restourants.ui.map

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restourants.data.repository.AuthRepository
import com.example.restourants.data.repository.UserRepository
import com.example.restourants.location.LocationTracker
import com.example.restourants.ui.auth.AuthViewModel
import com.google.ai.client.generativeai.type.content
import com.google.android.gms.maps.model.*
import com.google.maps.android.compose.*

@Composable
fun MapScreen(
    authViewModel: AuthViewModel = viewModel(),
    onLogout: () -> Unit
) {
    val state by authViewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(state.isLoggedIn) {
        if (!state.isLoggedIn) {
            onLogout()
        }
    }

    //Pamtimo da li imamo dozvolu za lokaciju
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    //Launcher koji trazi dozvolu od korisnika i upisuje rezultat u hasLocationPermission
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
    }

    //Pri prvom otvaranju ekrana trazimo dozvolu ako je nemamo
    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }


    val nis = LatLng(43.3209, 21.8958)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(nis, 12f)
    }

    val userRepo = remember { UserRepository() }
    val authRepo = remember { AuthRepository() }

    //Trenutna lokacija korisnika
    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    val locationTracker = remember { LocationTracker(context) }
    //Pamtimo da li smo vec jednom centrirali kameru na korisnika
    var hasCenteredOnUser by remember { mutableStateOf(false) }

    //Dok god imamo dozvolu, slusamo promene lokacije od Flow pomocu collect sve dok je ekran aktivan
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            locationTracker.locationUpdates().collect { newLocation ->
                userLocation = newLocation

                //Centriramo na korisnika
                if (!hasCenteredOnUser) {
                    cameraPositionState.position = CameraPosition.fromLatLngZoom(newLocation, 15f)
                    hasCenteredOnUser = true
                }

                //Evidencija lokacije u bazi, svaki put kad stigne nova pozicija (na ~5 sekundi)
                authRepo.currentUid()?.let { uid ->
                    userRepo.updateLocation(uid, newLocation.latitude, newLocation.longitude)
                }
            }
        }
    }

        Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            //isMyLocationEnabled crta plavu tacku na mapi na trenutnoj poziciji korisnika
            properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
            uiSettings = MapUiSettings(myLocationButtonEnabled = false)
        )

        Button(
            onClick = { authViewModel.logout() },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            Text("Logout")
        }
    }
}