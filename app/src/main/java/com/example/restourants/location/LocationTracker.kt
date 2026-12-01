package com.example.restourants.location

import android.annotation.SuppressLint
import android.content.Context
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.*
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class LocationTracker(context: Context) {

    //FusedLocationProviderClient je Google servis za dobijanje lokacije uredjaja, sam bira izmedju GPS-a i networka
    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    //U ViewModel, kamera na mapi pomocu ove klase prati korisnika i time se novi restoran dodaje u zavisnosti od njegove lokacije
    @SuppressLint("MissingPermission")
    fun locationUpdates(): Flow<LatLng> = callbackFlow {

        //LocationRequest opisuje kako cesto i koliko precizno zelimo lokaciju, a mi kazemo GPS uvek kad je moguce
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            1000L //azuriramo na svaku sekundu
        ).build()

        //Callback koji se poziva svaki put kad stigne nova lokacija, nasleđuje Google-ovu klasu LocationCallback
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                //Izvlacimo najnoviju lokaciju odavde
                result.lastLocation?.let { loc ->
                    //Saljemo novu lokaciju kroz Flow ka onome ko slusa, vadimo geog. sirinu i duzinu
                    trySend(LatLng(loc.latitude, loc.longitude))
                }
            }
        }

        //Pokretanje slusanja promena lokacija na glavnom thread-u
        fusedClient.requestLocationUpdates(request, callback, null)
        //Kada se Flow zatvori, prekidamo slusanje da ne trosimo bateriju
        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }

    }
}