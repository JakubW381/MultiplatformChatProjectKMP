package dev.aamgasi.charon

import AppTheme
import MyThemeColor
import PermissionScreen
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.aamgasi.charon.api.ApiRequests
import dev.aamgasi.charon.auth.appContext
import dev.aamgasi.charon.auth.TokenStorageAndroid
import dev.aamgasi.charon.screens.*
import dev.aamgasi.charon.screens.authScreens.LoginScreenAndroid
import dev.aamgasi.charon.screens.authScreens.RegisterScreenAndroid
import dev.aamgasi.charon.screens.conversationScreens.ConversationScreen
import dev.aamgasi.charon.screens.conversationScreens.ArchiveScreen
import dev.aamgasi.charon.screens.conversationScreens.DrawerType
import dev.aamgasi.charon.screens.conversationScreens.AIConversationScreen
import dev.aamgasi.charon.screens.groupChatFunctionScreens.GroupAddScreen
import dev.aamgasi.charon.screens.groupChatFunctionScreens.CreateGroupChatScreen
import dev.aamgasi.charon.screens.groupChatFunctionScreens.ParticipantsScreen
import dev.aamgasi.charon.screens.menuScreens.HomeScreenAndroid
import dev.aamgasi.charon.screens.menuScreens.InvitationScreen
import dev.aamgasi.charon.screens.menuScreens.UserScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

//TODO dokończyć wizualizacje przy nowym theme:

//TODO usprawnienie obsługi wyjątków z serwera

//TODO userScreen uzupełnienie funkcjonalności: Themes ; softDelefeAcc ; bioUpdate ; usernameUpdate

//TODO więcej języków za pomocą XML Stringów

//TODO szyfrowanie wiadomości E2EE

class MainActivity : ComponentActivity() {

    private lateinit var tokenStorage: TokenStorageAndroid
    private val apiRequests = ApiRequests()

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        appContext = application

        setContent {
            val navController = rememberNavController()
            val vm: MVVM by viewModels()
            val lifecycleOwner = LocalLifecycleOwner.current
            tokenStorage = TokenStorageAndroid(this)
            val currentUser by vm.currentUser.collectAsState()
            val selectedTheme by remember(currentUser) {
                mutableStateOf(currentUser?.theme ?: MyThemeColor.MAIN)
            }



            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            CoroutineScope(Dispatchers.IO).launch {
                                val token = tokenStorage.getToken()
                                if (token != null) {
                                    try {
                                        val response = apiRequests.getMe(token)
                                        if (response.status.value in 200..299) {
                                            vm.webSocketConnect(token)
                                        } else {
                                            tokenStorage.clearToken()
                                            withContext(Dispatchers.Main) {
                                                navController.navigate("login") {
                                                    popUpTo("splash") { inclusive = true }
                                                    launchSingleTop = true
                                                }
                                            }
                                        }
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                        withContext(Dispatchers.Main) {
                                            navController.navigate("login") {
                                                popUpTo("splash") { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                } else {
                                    tokenStorage.clearToken()
                                    withContext(Dispatchers.Main) {
                                        navController.navigate("login") {
                                            popUpTo("splash") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            }

                        }
                        Lifecycle.Event.ON_STOP -> {
                            CoroutineScope(Dispatchers.IO).launch {
                                vm.webSocketDisconnect()
                            }
                        }
                        else -> {}
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)

                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    CoroutineScope(Dispatchers.IO).launch {
                        vm.webSocketDisconnect()
                    }
                }
            }


            AppTheme(
                darkTheme = isSystemInDarkTheme(),
                dynamicColor = false,
                selectedTheme = selectedTheme
            ) {
                WindowCompat.setDecorFitsSystemWindows(window,false)
                window.statusBarColor = MaterialTheme.colorScheme.primaryContainer.toArgb()
                window.navigationBarColor = MaterialTheme.colorScheme.primary.toArgb()
                getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)

                tokenStorage = TokenStorageAndroid(this)

                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isSystemInDarkTheme()
                controller.isAppearanceLightNavigationBars = !isSystemInDarkTheme()



                LaunchedEffect(Unit) {
                    val token = tokenStorage.getToken()
                    if (token == null) {
                        tokenStorage.clearToken()
                        navController.navigate("login") {
                            popUpTo(navController.graph.startDestinationId) { inclusive = true }
                            launchSingleTop = true
                        }
                    } else {
                        try {
                            val response = apiRequests.getMe(token)
                            if (response.status.value in 200..299) {
                                navController.navigate("home") {
                                    popUpTo(navController.graph.startDestinationId) { inclusive = true }
                                    launchSingleTop = true
                                }
                            } else {
                                tokenStorage.clearToken()
                                navController.navigate("login") {

                                    popUpTo(navController.graph.startDestinationId) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            navController.navigate("login") {
                                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                }
                DisposableEffect(Unit) {
                    onDispose {
                        CoroutineScope(Dispatchers.IO).launch {
                            vm.webSocketDisconnect()
                        }
                    }
                }

                NavHost(navController, startDestination = "splash") {
                    composable("splash") {
                        WindowCompat.setDecorFitsSystemWindows(window,false)
                        window.statusBarColor = MaterialTheme.colorScheme.primary.toArgb()
                        window.navigationBarColor = MaterialTheme.colorScheme.primary.toArgb()
                        SplashScreen(navController = navController, tokenStorage)
                    }
                    composable("login") {
                        WindowCompat.setDecorFitsSystemWindows(window,false)
                        window.statusBarColor = MaterialTheme.colorScheme.primary.toArgb()
                        window.navigationBarColor = MaterialTheme.colorScheme.primary.toArgb()
                        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                        LoginScreenAndroid(navController = navController, vm, context = this@MainActivity)
                    }
                    composable("home") {
                        WindowCompat.setDecorFitsSystemWindows(window,false)
                        window.statusBarColor = MaterialTheme.colorScheme.primaryContainer.toArgb()
                        window.navigationBarColor = MaterialTheme.colorScheme.primaryContainer.toArgb()
                        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                        HomeScreenAndroid(navController = navController, vm = vm, context = this@MainActivity)
                    }
                    composable("register") {
                        WindowCompat.setDecorFitsSystemWindows(window,false)
                        window.statusBarColor = MaterialTheme.colorScheme.primary.toArgb()
                        window.navigationBarColor = MaterialTheme.colorScheme.primary.toArgb()
                        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                        RegisterScreenAndroid(navController = navController, vm, context = this@MainActivity)
                    }
                    composable("userSettings") {
                        UserScreen(vm = vm, navController = navController, tokenStorage, this@MainActivity)
                    }
                    composable("invitations") {
                        InvitationScreen(vm = vm, navController = navController, tokenStorage)
                    }
                    composable("groupChatCreator") {
                        CreateGroupChatScreen(vm = vm, navController = navController, tokenStorage, this@MainActivity)
                    }
                    composable("archiveScreen/{archiveType}") {backStackEntry ->
                        val archiveType = DrawerType.valueOf(backStackEntry.arguments?.getString("archiveType") ?: "")
                        ArchiveScreen(
                            vm = vm,
                            navController = navController,
                            tokenStorage = tokenStorage,
                            drawerType = archiveType,
                            context = this@MainActivity
                        )
                    }
                    composable("addParticipantsScreen/{conversationId}") {backStackEntry ->
                        val conversationId = backStackEntry.arguments?.getString("conversationId") ?: ""
                        GroupAddScreen(vm = vm, navController = navController,vm.groupChats.value.first { x -> x.id == conversationId }, tokenStorage)
                    }
                    composable("participantsScreen/{conversationId}") {backStackEntry ->
                        val conversationId = backStackEntry.arguments?.getString("conversationId") ?: ""
                        ParticipantsScreen(vm = vm, navController = navController,conversationId = conversationId, tokenStorage = tokenStorage)
                    }
                    composable("permissionScreen/{conversationId}") {backStackEntry ->
                        val conversationId = backStackEntry.arguments?.getString("conversationId") ?: ""
                        PermissionScreen(vm = vm, navController = navController,conversationId = conversationId, tokenStorage = tokenStorage)
                    }
                    composable("conversation/{conversationId}/{conversationName}") { backStackEntry ->
                        val conversationId = backStackEntry.arguments?.getString("conversationId") ?: ""
                        val conversationName = backStackEntry.arguments?.getString("conversationName") ?: ""
                        WindowCompat.setDecorFitsSystemWindows(window,false)
                        window.statusBarColor = MaterialTheme.colorScheme.primary.toArgb()
                        window.navigationBarColor = MaterialTheme.colorScheme.primary.toArgb()
                        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                        ConversationScreen(
                            vm = vm,
                            navController = navController,
                            conversationId = conversationId,
                            conversationName = conversationName,
                            context = this@MainActivity
                        )
                    }
                    composable("aiConversation") { backStackEntry ->
                        WindowCompat.setDecorFitsSystemWindows(window,false)
                        window.statusBarColor = MaterialTheme.colorScheme.primary.toArgb()
                        window.navigationBarColor = MaterialTheme.colorScheme.primary.toArgb()
                        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                        AIConversationScreen(
                            vm = vm,
                            navController = navController,
                            context = this@MainActivity
                        )
                    }
                }
            }
        }
    }
}
