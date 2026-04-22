package dev.aamgasi.charon.screens.conversationScreens

import GroupProfileComponent
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.TokenStorageAndroid
import dev.aamgasi.charon.components.ProfileComponent
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.conversation.Conversation
import dev.aamgasi.charon.screens.menuScreens.ConversationRecord
import dev.aamgasi.charon.screens.menuScreens.GroupChatRecord

enum class DrawerType{
    ARCHIVE,
    MUTED,
    BLOCKED
}

@Composable
fun ArchiveScreen(
    tokenStorage : TokenStorageAndroid,
    navController: NavController,
    drawerType : DrawerType,
    vm : MVVM,
    context : Context
){

    var showProfile by remember { mutableStateOf(false) }
    var showGroup by remember { mutableStateOf(false) }

    var selectedProfile  by remember { mutableStateOf<UserInfo?>(null) }
    var selectedGroup  by remember { mutableStateOf<Conversation?>(null) }

    if (showProfile && selectedProfile != null) {
        ProfileComponent(userInfo = selectedProfile!!, vm = vm, navController = navController, tokenStorage = tokenStorage) {
            showProfile = false
        }
    }

    if (showGroup && selectedGroup != null ) {
        GroupProfileComponent(conversation = selectedGroup!!, vm, context, navController,tokenStorage) {
            showGroup = false
        }
    }

    val currentUser = vm.currentUser.collectAsState().value ?: return

    val conversations by when(drawerType){
        DrawerType.ARCHIVE -> vm.archiveChats.collectAsState()
        DrawerType.MUTED -> vm.mutedChats.collectAsState()
        DrawerType.BLOCKED -> vm.blockedChats.collectAsState()
    }
    val fetchConversations: suspend () -> Unit = {
        val token = tokenStorage.getToken()
        if (token != null) {
            when(drawerType){
                DrawerType.ARCHIVE -> vm.getArchiveChats(token)
                DrawerType.MUTED -> vm.getMutedChats(token)
                DrawerType.BLOCKED -> vm.getBlockedChats(token)
            }
        } else {
            tokenStorage.clearToken()
            navController.navigate("login") {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(Unit) {
        fetchConversations()
    }

    Scaffold(
        topBar ={
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clip(
                        RoundedCornerShape(
                            topStart = 0.dp,
                            topEnd = 0.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 16.dp
                        )
                    )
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
                            .padding(start = 16.dp)
                            .size(40.dp)
                            .clickable(onClick = { navController.popBackStack() }),
                        painter = painterResource(R.drawable.back),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        contentDescription = "Back"
                    )
                }
            }
        }
    ) { innerPadding ->
        if(conversations.isEmpty()){
            Column (
                modifier = Modifier.fillMaxSize().background(color = MaterialTheme.colorScheme.primary).padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ){
                Icon(
                    modifier = Modifier.size(150.dp),
                    painter = painterResource(R.drawable.charonlogoblack),
                    tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                    contentDescription = "Charon"
                )
                Spacer(Modifier.height(8.dp))
                Text("Nothing to see here...",fontSize = 30.sp,color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f), textAlign = TextAlign.Center)
            }
        }else{
            LazyColumn(
                Modifier.fillMaxSize().background(color = MaterialTheme.colorScheme.primary).padding(innerPadding)
            ) {
                items(conversations){ conversation ->
                    if (conversation.type.name == "GROUP"){
                        GroupChatRecord(currentUser,conversation,navController , {
                            selectedGroup = conversation
                            showGroup = true
                        })
                    }else{
                        ConversationRecord(currentUser,conversation,navController, {
                            val friend = conversation.participants.first{ it.id != currentUser.id}
                            selectedProfile = friend
                            showProfile = true
                        })
                    }
                }
            }
        }
    }
}
