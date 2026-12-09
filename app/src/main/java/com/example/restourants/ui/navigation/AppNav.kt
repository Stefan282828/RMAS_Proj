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
                    navController.navigate(Routes.MAP) {
                        //Izbacuju se svi prethodni ekrani dok se ne dodje do LoginScreena, a
                        //inclusive kaze da se tu racuna i LginScreen, jer kada se ulogujemo
                        //necemo se vracati na formu za login, pa kada uradimo back gasi se app
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                //Posto smo u register usli iz logina, kada uradimo popBackStack izbacuje se
                //register ekran i odmah ispod je login, tako da nas vraca tamo gde treba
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