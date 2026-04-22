package dev.aamgasi.charon.screens.groupChatFunctionScreens

import android.content.Context
import android.widget.Toast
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
import dev.aamgasi.charon.model.Friendship.FriendshipDTO
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.dto.GroupConversationDto
import dev.aamgasi.charon.model.user.user.User
import io.ktor.http.*
import kotlinx.coroutines.launch

@Composable
fun CreateGroupChatScreen(
    vm: MVVM,
    navController: NavController,
    tokenStorage: TokenStorageAndroid,
    context: Context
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

    val filteredFriends = remember(searchQuery, friendList) {
        friendList.filter {
            val friend = if (it.receiver.id == currentUser?.id) it.requester else it.receiver
            friend.username.contains(searchQuery, ignoreCase = true)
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
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(12.dp)
                    )
                    .background(MaterialTheme.colorScheme.secondary)
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ){
                AsyncImage(
                    model = "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noconvo_bhuvp6.png",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("Group Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onPrimary,
                        focusedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
                
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    scope.launch {
                        val token = tokenStorage.getToken()
                        val ids = selectedParticipants.map { x -> x.id }
                        val dto = GroupConversationDto(groupName, ids)
                        if (token != null) {
                            val status = vm.createGroupChat(token, dto)
                            if (status == HttpStatusCode.OK) {
                                navController.navigate("home")
                            } else {
                                Toast.makeText(context, status.toString(), Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                }
            ) {
                Text("Create")
            }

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

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search friends") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text("Friends:")
            LazyColumn {
                items(filteredFriends) { friend ->
                    FriendRecord(friend, currentUser!!, selectedParticipants)
                }
            }
        }
    }
}

@Composable
fun FriendRecord(
    friendshipDTO: FriendshipDTO,
    currentUser: User,
    participants: MutableList<UserInfo>
) {
    val friend: UserInfo = if (friendshipDTO.receiver.id == currentUser.id)
        friendshipDTO.requester
    else
        friendshipDTO.receiver

    val isAdded by remember { derivedStateOf { participants.contains(friend) } }

    Column(
        Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth()
        ){
            AsyncImage(
                model = friend.avatar ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                contentDescription = "User Avatar",
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Crop
            )
            Text(friend.username)
        }
        Button(
            modifier = Modifier.align(Alignment.End),
            onClick = {
                if (!isAdded) {
                    participants.add(friend)
                } else {
                    participants.remove(friend)
                }
            }
        ) {
            Text(if (isAdded) "Remove" else "Add")
        }
    }
}
