package dev.aamgasi.charon.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import dev.aamgasi.charon.R
import dev.aamgasi.charon.api.ApiRequests
import dev.aamgasi.charon.auth.TokenStorageAndroid
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(navController: NavController, tokenStorage: TokenStorageAndroid) {
    val apiRequests = ApiRequests()
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            modifier = Modifier.size(128.dp),
            painter = painterResource(R.drawable.charonlogoblack),
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            contentDescription = "Charon"
        )
    }

    LaunchedEffect(Unit) {
        val token = tokenStorage.getToken()
        if (token == null) {
            navController.navigate("login") {
                popUpTo("splash") { inclusive = true }
                launchSingleTop = true
            }
        } else {
            try {
                val response = apiRequests.getMe(token)
                if (response.status.value in 200..299) {
                    navController.navigate("home") {
                        popUpTo("splash") { inclusive = true }
                        launchSingleTop = true
                    }
                } else {
                    navController.navigate("login") {
                        popUpTo("splash") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } catch (e: Exception) {
                navController.navigate("login") {
                    popUpTo("splash") { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }
}
