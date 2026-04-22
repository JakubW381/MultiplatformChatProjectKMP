import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.aamgasi.charon.api.ApiRequests
import dev.aamgasi.charon.auth.AuthService
import dev.aamgasi.charon.auth.provideTokenStorage
import kotlinx.coroutines.launch

private enum class SharedDestination {
    Splash,
    Login,
    Home
}

@Composable
fun ChatAppShared() {
    val tokenStorage = remember { provideTokenStorage() }
    val authService = remember { AuthService() }
    val apiRequests = remember { ApiRequests() }
    val scope = rememberCoroutineScope()

    var destination by remember { mutableStateOf(SharedDestination.Splash) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val token = tokenStorage.getToken()
        destination = if (token == null) {
            SharedDestination.Login
        } else {
            try {
                val response = apiRequests.getMe(token)
                if (response.status.value in 200..299) {
                    SharedDestination.Home
                } else {
                    tokenStorage.clearToken()
                    SharedDestination.Login
                }
            } catch (_: Exception) {
                tokenStorage.clearToken()
                SharedDestination.Login
            }
        }
    }

    AppTheme(
        darkTheme = false,
        dynamicColor = false,
        selectedTheme = MyThemeColor.MAIN
    ) {
        when (destination) {
            SharedDestination.Splash -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "Checking session...",
                        modifier = Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            SharedDestination.Login -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Charon Login",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        visualTransformation = PasswordVisualTransformation()
                    )

                    Button(
                        onClick = {
                            scope.launch {
                                isBusy = true
                                errorMessage = null
                                try {
                                    val token = authService.login(email.trim(), password)
                                    if (token == null) {
                                        errorMessage = "Authentication failed"
                                    } else {
                                        tokenStorage.saveToken(token)
                                        destination = SharedDestination.Home
                                    }
                                } catch (_: Exception) {
                                    errorMessage = "Login request failed"
                                } finally {
                                    isBusy = false
                                }
                            }
                        },
                        enabled = !isBusy && email.isNotBlank() && password.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                    ) {
                        Text(if (isBusy) "Signing in..." else "Sign in")
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
            }

            SharedDestination.Home -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "You are logged in",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                tokenStorage.clearToken()
                                destination = SharedDestination.Login
                            }
                        },
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        Text("Logout")
                    }
                }
            }
        }
    }
}
