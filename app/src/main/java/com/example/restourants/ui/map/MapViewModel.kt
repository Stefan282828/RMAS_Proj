package com.example.restourants.ui.map

import androidx.lifecycle.ViewModel
import com.example.restourants.data.repository.RestaurantRepository

class MapViewModel(
    private val repo: RestaurantRepository = RestaurantRepository()
) : ViewModel() {

}