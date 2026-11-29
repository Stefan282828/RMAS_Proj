package com.example.restourants.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.restourants.data.repository.AuthRepository
import com.example.restourants.ui.auth.LoginScreen
import com.example.restourants.ui.auth.RegisterScreen
import com.example.restourants.ui.map.MapScreen

@Composable
fun AppNav(
    navController: NavHostController = rememberNavController(),
    authRepo: AuthRepository = AuthRepository()
) {
    //Pocetni ekran zavisi od toga da li je korisnik vec prijavljen
    val startDestination = if (authRepo.isLoggedIn()) Routes.MAP else Routes.LOGIN

    NavHost(navController = navController, startDestination = startDestination) {

        composable(Routes.LOGIN) {
            LoginScreen(
                onGoRegister = { navController.navigate(Routes.REGISTER) },
                onGoMap = {
                    //Brise login iz back stack-a da korisnik ne moze da se vrati na njega dugmetom Nazad
                    navController.navigate(Routes.MAP) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onGoToLogin = { navController.popBackStack() },
                onRegisterSuccess = {
                    navController.navigate(Routes.MAP) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.MAP) {
            MapScreen(
                onLogout = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.MAP) { inclusive = true }
                    }
                }
            )
        }
    }
}