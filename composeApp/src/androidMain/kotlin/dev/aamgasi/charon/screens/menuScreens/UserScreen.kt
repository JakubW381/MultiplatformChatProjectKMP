package dev.aamgasi.charon.screens.menuScreens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.AuthService
import dev.aamgasi.charon.auth.TokenStorageAndroid
import dev.aamgasi.charon.util.ImageFromUrl
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.LayoutDirection
import dev.aamgasi.charon.components.NotificationsComponent
import dev.aamgasi.charon.components.ThemeComponent


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserScreen(vm: MVVM, navController: NavController, tokenStorage: TokenStorageAndroid, context: Context) {
    val currentUser by vm.currentUser.collectAsState()
    val authService = AuthService()
    val scope = rememberCoroutineScope()
    val isLoading by vm.isLoading.collectAsState()

    var bio by remember { mutableStateOf(currentUser?.bio) }
    var bioDialog by remember { mutableStateOf(false) }
    var avatarDialog by remember { mutableStateOf(false) }

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    var showDialog by remember { mutableStateOf(false) }
    var themeDialog  by remember { mutableStateOf(false) }
    var notificationDialog by remember{ mutableStateOf(false)}

    if (themeDialog) {
        ThemeComponent(
            vm,
            context,
            navController
        ) {
            themeDialog = false
        }
    }
    if (notificationDialog) {
        NotificationsComponent(
            vm,
            tokenStorage
        ) {
            notificationDialog = false
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = PickVisualMedia()
    ) { uri: Uri? ->
        selectedImageUri = uri
        if (uri != null) {
            showDialog = true
        }
    }

    LaunchedEffect(Unit) {
        val token = tokenStorage.getToken()
        if (token == null) {
            navController.navigate("login") {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        } else {
            try {
                vm.getCurrentUser(token)
                vm.getNotifications(token)
            } catch (e: Exception) {
                e.printStackTrace()
                tokenStorage.clearToken()
                navController.navigate("login") {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }
    Scaffold(
        contentWindowInsets = WindowInsets.safeContent,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(
                            topStart = 0.dp,
                            topEnd = 0.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp
                        )
                    )
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 62.dp)
                        .padding(bottom = 16.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        modifier = Modifier.size(64.dp),
                        painter = painterResource(R.drawable.charonlogoblack),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        contentDescription = "Charon"
                    )

                    Icon(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 32.dp)
                            .size(40.dp)
                            .clickable(onClick = { navController.popBackStack() }),
                        painter = painterResource(R.drawable.back),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        contentDescription = "Back"
                    )
                    Icon(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 32.dp)
                            .size(40.dp)
                            .clickable(onClick = { notificationDialog = true } ),
                        painter = painterResource(R.drawable.notifications),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        contentDescription = "Notifications"
                    )
                }
            }
        },
        bottomBar = {
            if (bioDialog) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.onPrimary,
                            RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                        )
                        .padding(16.dp)
                        .padding(bottom = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Bio Update",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                bioDialog = false
                                bio = currentUser?.bio
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onPrimary)
                        }

                        Button(
                            onClick = {
                                scope.launch{
                                    val token = tokenStorage.getToken()
                                    if (token != null && bio != null) {
                                        vm.bioUpdate(token,bio!!)
                                    } else {
                                        navController.navigate("login") {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                                bioDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Confirm", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            if (selectedImageUri != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.onPrimary,
                            RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                        )
                        .padding(16.dp)
                        .padding(bottom = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Avatar Update",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                avatarDialog = false
                                selectedImageUri = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onPrimary)
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    val token = tokenStorage.getToken()
                                    if (token == null) {
                                        navController.navigate("login") {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    } else {
                                        try {
                                            vm.uploadAvatar(context, token, selectedImageUri!!)
                                            vm.getCurrentUser(token)
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                            tokenStorage.clearToken()
                                            navController.navigate("login") {
                                                popUpTo(0) { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                    avatarDialog = false
                                    selectedImageUri = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Confirm", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

        }
    ) { innerPadding ->

        val adjustedPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(LayoutDirection.Ltr),
            top = innerPadding.calculateTopPadding() - 16.dp,
            end = innerPadding.calculateEndPadding(LayoutDirection.Ltr),
            bottom = innerPadding.calculateBottomPadding()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(adjustedPadding)
                .background(MaterialTheme.colorScheme.primary)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(
                            topStart = 0.dp,
                            topEnd = 0.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp
                        )
                    )
                    .background(MaterialTheme.colorScheme.primaryContainer)

                    .padding(horizontal = 26.dp, vertical = 16.dp)
                    .padding(top = 16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )
                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 32.dp)
                                .padding(bottom = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    } else {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(
                                        RoundedCornerShape(12.dp)
                                    )
                                    .background(MaterialTheme.colorScheme.secondary)
                                    .padding(20.dp),
                                horizontalArrangement = Arrangement.spacedBy(32.dp)
                            ) {
                                val avatarUrl = selectedImageUri ?: (currentUser?.avatar
                                    ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png")

                                val imageRequest = ImageRequest.Builder(LocalContext.current)
                                    .data(avatarUrl)
                                    .memoryCachePolicy(CachePolicy.DISABLED)
                                    .diskCachePolicy(CachePolicy.DISABLED)
                                    .build()

                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    AsyncImage(
                                        model = imageRequest,
                                        contentDescription = "Image",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clip(RoundedCornerShape(12.dp))
                                    )

                                    Icon(
                                        painter = painterResource(id = R.drawable.edit),
                                        contentDescription = "Edit",
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .size(30.dp)
                                            .background(
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                                shape = CircleShape
                                            )
                                            .padding(4.dp)
                                            .clickable(onClick = {
                                                launcher.launch(
                                                    PickVisualMediaRequest(
                                                        PickVisualMedia.ImageOnly
                                                    )
                                                )
                                            })
                                    )
                                }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = currentUser?.username ?: "empty",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSecondary,
                                    )
                                    Text(
                                        text = currentUser?.email ?: "empty",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.75f)
                                    )
                                }
                            }
                            Spacer(
                                modifier = Modifier.height(10.dp)
                            )
                            OutlinedTextField(
                                enabled = true,
                                value = bio ?: "",
                                onValueChange = {
                                    bio = it
                                    bioDialog = bio != currentUser?.bio
                                },
                                label = { Text("Bio:") },
                                minLines = 5,
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.onPrimary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.secondary,
                                    focusedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    unfocusedLabelColor = MaterialTheme.colorScheme.secondary,
                                    focusedTextColor = MaterialTheme.colorScheme.onPrimary,
                                    unfocusedTextColor = MaterialTheme.colorScheme.secondary
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.padding(16.dp),
            ) {
                OptionButton(
                    onClick = {
                        themeDialog = true
                    },
                    painter = painterResource(R.drawable.theme),
                    text = "Themes"
                )
                OptionButton(
                    onClick = {
                        navController.navigate("archiveScreen/ARCHIVE")
                    },
                    painter = painterResource(R.drawable.archive),
                    text = "Archivised Conversations"
                )
                OptionButton(
                    onClick = {
                        navController.navigate("archiveScreen/MUTED")
                    },
                    painter = painterResource(R.drawable.mute),
                    text = "Muted Conversations"
                )
                OptionButton(
                    onClick = {
                        navController.navigate("archiveScreen/BLOCKED")
                    },
                    painter = painterResource(R.drawable.block),
                    text = "Blocked Users"
                )
                OptionButton(
                    onClick = {

                    },
                    painter = painterResource(R.drawable.settings),
                    text = "Account Security"
                )
                OptionButton(
                    onClick = {
                        scope.launch {
                            authService.logout()
                            tokenStorage.clearToken()
                            vm.webSocketDisconnect()
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    painter = painterResource(R.drawable.logout),
                    text = "Logout"
                )
                OptionButton(
                    onClick = {

                    },
                    painter = painterResource(R.drawable.acc_icon),
                    text = "Delete Account"
                )
            }
        }
    }
}

@Composable
fun OptionButton(
    onClick: () -> Unit,
    text: String,
    painter: Painter
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painter,
                contentDescription = text,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.4f)
        )
    }
}
