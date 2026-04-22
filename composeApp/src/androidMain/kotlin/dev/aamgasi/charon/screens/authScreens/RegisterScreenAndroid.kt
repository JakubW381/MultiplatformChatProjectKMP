package dev.aamgasi.charon.screens.authScreens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.AuthService
import dev.aamgasi.charon.auth.TokenStorageAndroid
import kotlinx.coroutines.launch

@Composable
fun RegisterScreenAndroid(
    navController: NavController,
    vm: MVVM,
    context: Context
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var usernameError by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val tokenStorageAndroid = TokenStorageAndroid(context)
    val authService = AuthService()

    fun isValidEmail(email: String): Boolean {
        val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$")
        return emailRegex.matches(email)
    }

    Scaffold { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.primary)
                .padding(innerPadding)
                .padding(top = 50.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                modifier = Modifier
                    .width(100.dp)
                    .height(100.dp),
                painter = painterResource(R.drawable.charonlogoblack),
                tint = MaterialTheme.colorScheme.onPrimary,
                contentDescription = "Charon"
            )
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Create Account",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            if (it.isNotBlank()) usernameError = false
                        },
                        label = { Text("Username") },
                        singleLine = true,
                        isError = usernameError,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (usernameError) Color(0xFF4A0404) else MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = if (usernameError) Color(0xFF4A0404) else MaterialTheme.colorScheme.onPrimary,
                            focusedLabelColor = if (usernameError) Color(0xFF4A0404) else MaterialTheme.colorScheme.onPrimary,
                            unfocusedLabelColor = if (usernameError) Color(0xFF4A0404) else MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    if (usernameError) {
                        Text(
                            text = "Username nie może być pusty!",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            if (it.isNotBlank() && isValidEmail(it)) emailError = false
                        },
                        label = { Text("Email") },
                        singleLine = true,
                        isError = emailError,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (emailError) Color(0xFF4A0404) else MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = if (emailError) Color(0xFF4A0404) else MaterialTheme.colorScheme.onPrimary,
                            focusedLabelColor = if (emailError) Color(0xFF4A0404) else MaterialTheme.colorScheme.onPrimary,
                            unfocusedLabelColor = if (emailError) Color(0xFF4A0404) else MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    if (emailError) {
                        Text(
                            text = "Podaj poprawny email!",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            passwordError = it.length < 8
                        },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = passwordError,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (passwordError) Color(0xFF4A0404) else MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = if (passwordError) Color(0xFF4A0404) else MaterialTheme.colorScheme.onPrimary,
                            focusedLabelColor = if (passwordError) Color(0xFF4A0404) else MaterialTheme.colorScheme.onPrimary,
                            unfocusedLabelColor = if (passwordError) Color(0xFF4A0404) else MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    if (passwordError) {
                        Text(
                            text = "Hasło musi mieć minimum 8 znaków!",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            usernameError = username.isBlank()
                            emailError = email.isBlank() || !isValidEmail(email)
                            passwordError = password.length < 8

                            if (usernameError || emailError || passwordError) {
                                Toast.makeText(
                                    context,
                                    "Sprawdź dane: popraw username, email i hasło (min 8 znaków)",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }

                            scope.launch {
                                val response = authService.register(email, username, password)
                                if (response.contains("Successfully")) {
                                    Toast.makeText(context, "Signed Up Successfully!", Toast.LENGTH_SHORT)
                                        .show()
                                    val token = authService.login(email, password)
                                    if (token != null) {
                                        tokenStorageAndroid.saveToken(token)
                                        Toast.makeText(
                                            context,
                                            "Authentication Successful!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        vm.webSocketConnect(token)
                                        navController.navigate("home") {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    } else {
                                        Toast.makeText(context, "Authentication Error", Toast.LENGTH_SHORT)
                                            .show()
                                        navController.navigate("login") {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                } else {
                                    Toast.makeText(context, "Error: $response", Toast.LENGTH_SHORT)
                                        .show()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Text("Sign Up", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Already have an account?",
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Text("Sign In", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
