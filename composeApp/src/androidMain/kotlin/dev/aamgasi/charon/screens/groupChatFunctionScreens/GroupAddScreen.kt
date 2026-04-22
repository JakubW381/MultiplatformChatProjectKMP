package dev.aamgasi.charon.screens.groupChatFunctionScreens


import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.auth.TokenStorageAndroid
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.conversation.Conversation
import dev.aamgasi.charon.model.dto.GroupConversationDto
import kotlinx.coroutines.launch

@Composable
fun GroupAddScreen(
    vm: MVVM,
    navController: NavController,
    conversation : Conversation,
    tokenStorage: TokenStorageAndroid,
) {
    val currentUser by vm.currentUser.collectAsState()
    val friendList by vm.friends.collectAsState(emptyList())
    val selectedParticipants = remember { mutableStateListOf<UserInfo>() }
    var groupName by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val token = tokenStorage.getToken()
        if (token != null) {
            vm.getFriendList(token)
        } else {
            navController.navigate("login") {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val filteredFriends by remember(searchQuery, friendList, conversation?.participants) {
        derivedStateOf {
            friendList.filter { friendship ->
                val friend = if (friendship.receiver.id == currentUser?.id) {
                    friendship.requester
                } else {
                    friendship.receiver
                }

                friend.username.contains(searchQuery, ignoreCase = true) &&
                conversation?.participants?.any { it.id == friend.id } != true
            }
        }
    }


    Scaffold(
        modifier = Modifier.padding(vertical = 50.dp, horizontal = 12.dp)
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Text("Participants")
            LazyColumn {
                items(selectedParticipants) { friend ->
                    Text(friend.username)
                    HorizontalDivider(
                        Modifier.fillMaxWidth(),
                        thickness = 3.dp,
                        color = Color.DarkGray
                    )
                }
            }
            Button(
                modifier =  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor =  if(!selectedParticipants.isEmpty()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    contentColor = if(!selectedParticipants.isEmpty())  MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f)
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                enabled = !selectedParticipants.isEmpty(),
                onClick = {
                    scope.launch {
                        val token = tokenStorage.getToken()
                        val ids = selectedParticipants.map { x -> x.id }
                        val dto = GroupConversationDto(groupName, ids)
                        if (token != null) {
                            vm.addParticipants(token , dto, conversation.id, UserInfo(currentUser!!.id,currentUser!!.username!!,null,"",null))
                            //navController.navigate("conversation/${conversation.id}/${conversation.name}")
                            navController.popBackStack()
                        } else {
                            tokenStorage.clearToken()
                            vm.webSocketDisconnect()
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                }
            ) {
                Text("Invite")
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search friends") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onPrimary,
                    focusedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("Friends:")
            LazyColumn {
                items(filteredFriends) { friend ->
                    FriendRecord(friend, currentUser!!, selectedParticipants)
                }
            }
        }
    }
}
