package dev.aamgasi.charon.components

import ComponentButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import coil.compose.AsyncImage
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.TokenStorageAndroid
import dev.aamgasi.charon.model.Friendship.FriendshipDTO
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.user.Status
import kotlinx.coroutines.launch

@Composable
fun ProfileComponent(
    userInfo: UserInfo,
    vm: MVVM,
    navController: NavController,
    tokenStorage: TokenStorageAndroid,
    onDismissRequest: () -> Unit
) {

    val friends by vm.friends.collectAsState()
    val currentUser by vm.currentUser.collectAsState()
    val scope = rememberCoroutineScope()
    val isLoading by vm.isLoading.collectAsState(false)

    LaunchedEffect(Unit) {
        val token = tokenStorage.getToken()
        if (token != null) {
            vm.getFriendList(token)
            vm.getBlockedChats(token)
            vm.getMutedChats(token)
        } else {
            tokenStorage.clearToken()
            navController.navigate("login") {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }

    }

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 3.dp, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.onPrimary),
        ) {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(100.dp)
                    ) {
                        AsyncImage(
                            model = userInfo.avatar
                                ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                            contentDescription = "User Avatar",
                            modifier = Modifier
                                .size(100.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            Modifier
                                .size(12.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(
                                    if (userInfo.status == Status.ONLINE) Color.Green else Color.Gray
                                )
                                .border(1.dp, MaterialTheme.colorScheme.onPrimary, CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Text(
                        text = userInfo.username ?: "",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp, max = 500.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(vertical = 8.dp, horizontal = 12.dp)
                ) {
                    Text(
                        text = userInfo.bio?.takeIf { it.isNotBlank() } ?: "Bio:",
                        fontSize = 12.sp,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (userInfo.bio.isNullOrBlank())
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)
                        else
                            MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (!isLoading && (currentUser!!.id != userInfo.id)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        ComponentButton(
                            onClick = {
                                if (isFriend(userInfo, friends)) {
                                    scope.launch {
                                        val token = tokenStorage.getToken()
                                        if (token != null) {
                                            vm.unfriendUser(token, userInfo)
                                        } else {
                                            tokenStorage.clearToken()
                                            navController.navigate("login") {
                                                popUpTo(0) { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                } else {
                                    //TODO ASK FOR SIGN
                                }
                            },
                            painterResource = R.drawable.back,
                            text = if (isFriend(
                                    userInfo,
                                    friends
                                ) && (currentUser!!.id != userInfo.id)
                            ) "Remove from friends" else "Ask for Signature",
                            borderTop = 8,
                            borderBottom = 0
                        )
                        ComponentButton(
                            onClick = {
                                scope.launch {
                                    val token = tokenStorage.getToken()
                                    if (token != null) {
                                        if (!isMuted(userInfo, vm)) {
                                            val conversationId =
                                                vm.conversations.value.first { x -> x.participants.contains(userInfo) }.id
                                            vm.muteConversation(token, conversationId, "ONE")
                                        } else {
                                            val conversationId =
                                                vm.mutedChats.value.first { x -> x.participants.contains(userInfo) }.id
                                            vm.unmuteConversation(token, conversationId)
                                        }
                                    } else {
                                        tokenStorage.clearToken()
                                        navController.navigate("login") {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            },
                            painterResource = R.drawable.back,
                            text = if (!isMuted(userInfo, vm)) "Mute" else "UnMute",
                            borderTop = if (isFriend(userInfo, friends)) 0 else 8,
                            borderBottom = 0
                        )
                        ComponentButton(
                            onClick = {
                                scope.launch {
                                    val token = tokenStorage.getToken()
                                    if (token != null) {
                                        if (!isBlocked(userInfo, vm)) {
                                            vm.blockUser(token, userInfo.id)
                                        } else {
                                            vm.unblockUser(token, userInfo.id)
                                        }
                                    } else {
                                        tokenStorage.clearToken()
                                        navController.navigate("login") {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            },
                            painterResource = R.drawable.back,
                            text = if (!isBlocked(userInfo, vm)) "Block" else "UnBlock",
                            borderTop = 0,
                            borderBottom = 8
                        )
                    }
                } else if (isLoading) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }
    }
}

fun isFriend(userInfo: UserInfo, friends: List<FriendshipDTO>): Boolean {
    return friends.stream().anyMatch { x -> x.receiver.id == userInfo.id || x.requester.id == userInfo.id }
}

fun isMuted(userInfo: UserInfo, vm: MVVM): Boolean {
    val currentUserId = vm.currentUser.value?.id ?: return false
    return vm.mutedChats.value.any { conversation ->
        conversation.participants.map { it.id }.toSet() == setOf(currentUserId, userInfo.id)
    }
}

fun isGroupMuted(conversationId: String, vm: MVVM): Boolean {
    val currentUserId = vm.currentUser.value?.id ?: return false
    return vm.mutedChats.value.any { conversation ->
        conversation.id == conversationId
    }
}

fun isBlocked(userInfo: UserInfo, vm: MVVM): Boolean {
    val currentUserId = vm.currentUser.value?.id ?: return false
    return vm.blockedChats.value.any { conversation ->
        conversation.participants.map { it.id }.toSet() == setOf(currentUserId, userInfo.id)
    }
}
