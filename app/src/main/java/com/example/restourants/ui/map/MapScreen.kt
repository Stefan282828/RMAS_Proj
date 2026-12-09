package com.example.restourants.ui.map

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.restourants.data.repository.AuthRepository
import com.example.restourants.data.repository.UserRepository
import com.example.restourants.location.LocationTracker
import com.example.restourants.ui.auth.AuthViewModel
import com.example.restourants.ui.map.restaurantDialogs.AddRestaurantDialog
import com.example.restourants.ui.map.viewmodel.MapViewModel
import com.google.android.gms.maps.model.*
import com.google.maps.android.compose.*
import com.example.restourants.ui.map.restaurantDialogs.RestaurantDetailsDialog
import com.example.restourants.ui.map.restaurantDialogs.RestaurantListDialog
import com.example.restourants.ui.map.restaurantDialogs.RestaurantFiltersDialog
import com.example.restourants.ui.map.viewmodel.RestaurantFilters

@Composable
fun MapScreen(
    authViewModel: AuthViewModel = viewModel(),
    mapViewModel: MapViewModel = viewModel(),
    onLogout: () -> Unit
) {
    val authState by authViewModel.uiState.collectAsState()
    val restaurantState by mapViewModel.uiState.collectAsState()
    val context = LocalContext.current

    //Stanja za add restorane
    var showAddDialog by remember { mutableStateOf(false) }
    var showListDialog by remember { mutableStateOf(false) }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var userLocation by remember { mutableStateOf<LatLng?>(null) }

    //Nakon sto unesemo filtere, u viewmodel se menja stanje zbog onApply u showFilterDialogu
    //Zatim se vrsi rekompozicija i onda poziva izvrsava ovo, stavljamo ga pre mape da bi imali filtrirane restorane
    val filteredRestaurants = mapViewModel.filteredRestaurants(
        userLat = userLocation?.latitude,
        userLng = userLocation?.longitude
    )

    LaunchedEffect(authState.isLoggedIn) {
        if (!authState.isLoggedIn) {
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
        ){
            //Crtamo markere za restorane kada ih dodamo na mapi, kako bi se pojavili i bili vidljivi
            //restaurantState prati svaki restoran i cim se promeni stanje (da se neki doda) on registruje to
            filteredRestaurants.forEach { r ->
                Marker(
                    state = MarkerState(position = LatLng(r.lat, r.lng)),
                    title = r.name,
                    snippet = "${r.type} • ${"%.1f".format(r.avgRating)}",
                    onClick = {
                        mapViewModel.selectRestaurant(r.id, authRepo.currentUid())
                        true
                    }
                )
            }
        }

        //Dugme za logout i za listu restorana
        Row(
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { showFiltersDialog = true }) {
                Text("Filters", color = Color.Black)
            }
            OutlinedButton(onClick = { showListDialog = true }) {
                Text("List", color = Color.Black)
            }
            Button(onClick = {
                authViewModel.logout()
            }) { Text("Logout") }
        }


        //Dugme za dodavanje restorana na trenutnoj lokaciji na levoj strani ekrana
        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 48.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add restaurant")
        }
    }

    //Kada smo kliknuli na dugme, showAddDialog postaje true i iscrtava taj prozor preko map
    //tako sto zovemo nasu f-ju AddRestaurantDialog u kojoj smo napravili to
    if (showAddDialog) {
        AddRestaurantDialog(
            onDismiss = { showAddDialog = false },
            //Unete vrednosti, pa MapScreen uzima nasu lokaciju i podatke o prijavljenom nalogu i ako nije null, vrsimo addRestaurant
            onConfirm = { name, type, desc ->
                val loc = userLocation
                val uid = authState.currentUser?.uid ?: authRepo.currentUid()
                val username = authState.currentUser?.username ?: "User"

                if (loc != null && uid != null) {
                    mapViewModel.addRestaurant(name, type, desc, loc.latitude, loc.longitude, uid, username)
                }
                showAddDialog = false
            }
        )
    }

    //Kada smo kliknuli na dugme List, showListDialog postaje true i ovaj blok se izvrsava, tj poziva nasu fun RestaurantListDialog
    //Kada .selectRestaurant dobije r.id, automatski se aktivira blok ispod i mozemo otvoriti taj restoran
    if (showListDialog) {
        RestaurantListDialog(
            restaurants = filteredRestaurants,
            onRestaurantClick = { r ->
                mapViewModel.selectRestaurant(r.id, authRepo.currentUid())
                showListDialog = false
            },
            onDismiss = { showListDialog = false }
        )
    }

    //Isto kao iznad, samo za filtriranje restorana
    if (showFiltersDialog) {
        RestaurantFiltersDialog(
            restaurants = restaurantState.restaurants,
            currentFilters = restaurantState.filters,
            authors = restaurantState.restaurants.map { it.authorUsername }.distinct(),
            userLat = userLocation?.latitude,
            userLng = userLocation?.longitude,
            onApply = {
                mapViewModel.setFilters(it)
                showFiltersDialog = false
                showListDialog = true
            },
            onClear = { mapViewModel.setFilters(RestaurantFilters()) },
            onDismiss = { showFiltersDialog = false }
        )
    }

    //Kada kliknemo na restoran, automatski dobijamo njegov id ovde,
    //a onda linija ispod, uz taj id pronalazimo ceo objekat restoran koji je kliknut
    restaurantState.selectedRestaurantId?.let { id ->
        restaurantState.restaurants.find { it.id == id }?.let { restaurant ->
            RestaurantDetailsDialog(
                restaurant = restaurant,
                comments = restaurantState.comments,
                myRating = restaurantState.myRating,
                //Uzima korisnikov id i salje kliknutu ocenu
                onRate = { value ->
                    authRepo.currentUid()?.let { uid ->
                        mapViewModel.rate(id, uid, value)
                    }
                },
                //Uzima korisnikov profil i salje uneti tekst kao komentar
                onAddComment = { text ->
                    authState.currentUser?.let { user ->
                        mapViewModel.addComment(id, user.uid, user.username, text)
                    }
                },
                onDismiss = { mapViewModel.selectRestaurant(null, null) }
            )
        }
    }
}
