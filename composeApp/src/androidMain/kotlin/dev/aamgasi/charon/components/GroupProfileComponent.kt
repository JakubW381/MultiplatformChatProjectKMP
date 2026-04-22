import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import coil.compose.AsyncImage
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.TokenStorageAndroid
import dev.aamgasi.charon.components.ProfileComponent
import dev.aamgasi.charon.components.isGroupMuted
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.conversation.Conversation
import dev.aamgasi.charon.model.user.Status
import kotlinx.coroutines.launch


@Composable
fun GroupProfileComponent(
    conversation: Conversation,
    vm: MVVM,
    context: Context,
    navController: NavController,
    tokenStorage: TokenStorageAndroid,
    onDismissRequest: () -> Unit
) {

    var showProfile by remember { mutableStateOf(false) }
    var editMode by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var selectedProfile by remember { mutableStateOf<UserInfo?>(null) }
    val currentUser by vm.currentUser.collectAsState()

    var newName by remember { mutableStateOf(conversation.name) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val isLoading by vm.isLoading.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    if (showProfile && selectedProfile != null) {
        ProfileComponent(
            userInfo = selectedProfile!!,
            vm = vm,
            navController = navController,
            tokenStorage = tokenStorage
        ) {
            showProfile = false
        }
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 2.dp, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.onPrimary),
        ) {
            if (!isLoading) {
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
                                model = selectedImageUri ?: (conversation.avatar
                                    ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noconvo_bhuvp6.png"),
                                contentDescription = "Group Avatar",
                                modifier = if (!editMode || isLoading) Modifier
                                    .size(100.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                else Modifier
                                    .size(100.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(
                                        onClick = {
                                            launcher.launch(
                                                PickVisualMediaRequest(
                                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                                )
                                            )
                                        }
                                    ),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))
                        if (!editMode || isLoading) {
                            Text(
                                text = newName ?: (conversation?.name ?: conversation.participants.joinToString(
                                    separator = ", "
                                )),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            OutlinedTextField(
                                value = newName ?: "",
                                onValueChange = {
                                    newName = it
                                },
                                label = { Text("Name") },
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
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (!editMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                                .padding(6.dp)
                        ) {
                            LazyRow {
                                items(conversation.participants.toList().sortedBy { it.status != Status.ONLINE }
                                    .take(4)) { participant ->
                                    Box(
                                        Modifier
                                            .size(50.dp)
                                            .clickable(
                                                onClick = {
                                                    selectedProfile = participant
                                                    showProfile = true
                                                }
                                            )
                                    ) {
                                        AsyncImage(
                                            model = participant.avatar
                                                ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .alpha(if (participant.status == Status.OFFLINE) 0.5f else 1.0f)
                                        )
                                        Box(
                                            Modifier
                                                .size(6.dp)
                                                .align(Alignment.BottomEnd)
                                                .clip(CircleShape)
                                                .background(if (participant.status == Status.ONLINE) Color.Green else Color.Gray)
                                                .border(1.dp, MaterialTheme.colorScheme.onPrimary, CircleShape)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(5.dp))
                                }
                            }
                            if (conversation.participants.size > 4) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(color = MaterialTheme.colorScheme.onPrimary, text = "...")
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        ComponentButton(
                            onClick = {
                                editMode = true
                            },
                            painterResource = R.drawable.edit,
                            text = "Edit",
                            borderTop = 8,
                            borderBottom = 0
                        )
                        ComponentButton(
                            onClick = {
                                navController.navigate("participantsScreen/${conversation.id}")
                            },
                            painterResource = R.drawable.group_icon,
                            text = "Participants",
                            borderTop = 0,
                            borderBottom = 0
                        )
                        ComponentButton(
                            onClick = {
                                navController.navigate("permissionScreen/${conversation.id}")
                            },
                            painterResource = R.drawable.group_icon,
                            text = "Permissions",
                            borderTop = 0,
                            borderBottom = 0
                        )
                        ComponentButton(
                            onClick = {
                                navController.navigate("addParticipantsScreen/${conversation.id}")
                            },
                            painterResource = R.drawable.invite_icon,
                            text = "Invite",
                            borderTop = 0,
                            borderBottom = 0
                        )
                        ComponentButton(
                            onClick = {
                                scope.launch {
                                    val token = tokenStorage.getToken()
                                    if (token != null) {
                                        if (!isGroupMuted(conversation.id, vm)) {
                                            vm.muteConversation(token, conversation.id, "GROUP")
                                        } else {
                                            vm.unmuteConversation(token, conversation.id)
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
                            painterResource = R.drawable.mute,
                            text = if (!isGroupMuted(conversation.id, vm)) "Mute" else "UnMute",
                            borderTop = 0,
                            borderBottom = 0
                        )
                        ComponentButton(
                            onClick = {
                                scope.launch {
                                    val token = tokenStorage.getToken()
                                    if (token != null) {
                                        vm.leaveConversation(
                                            token,
                                            conversation.id,
                                            UserInfo(
                                                currentUser!!.id,
                                                currentUser!!.username!!,
                                                currentUser!!.avatar,
                                                currentUser!!.bio,
                                                currentUser!!.status
                                            )
                                        )
                                        navController.navigate("home") {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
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
                            painterResource = R.drawable.logout,
                            text = "Leave",
                            borderTop = 0,
                            borderBottom = 8
                        )
                    } else {
                        Spacer(Modifier.height(16.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = if (!isLoading) Modifier
                                    .height(50.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable(
                                        onClick = {
                                            editMode = false
                                            selectedImageUri = null
                                            newName = null
                                        }
                                    )
                                    .padding(horizontal = 12.dp)
                                else
                                    Modifier
                                        .height(50.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.back),
                                    contentDescription = "Cancel",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(Modifier.width(16.dp))
                                Text("Cancel")
                            }
                            Row(
                                modifier = if (!isLoading) Modifier
                                    .height(50.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable(
                                        onClick = {
                                            scope.launch {
                                                val token = tokenStorage.getToken()
                                                if (token != null) {
                                                    vm.updateGroup(
                                                        context = context,
                                                        token = token,
                                                        avatar = selectedImageUri,
                                                        name = newName ?: "",
                                                        conversationId = conversation.id,
                                                    )
                                                }
                                            }
                                        }
                                    )
                                    .padding(horizontal = 12.dp)
                                else
                                    Modifier
                                        .height(50.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.edit),
                                    contentDescription = "Accept",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(Modifier.width(16.dp))
                                Text("Accept")
                            }
                        }
                    }
                }
            } else {
                Box(
                    Modifier.fillMaxSize().height(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

@Composable
fun ComponentButton(
    onClick: () -> Unit,
    painterResource: Int,
    text: String,
    borderTop: Int,
    borderBottom: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(
                color = MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(
                    topStart = borderTop.dp,
                    topEnd = borderTop.dp,
                    bottomStart = borderBottom.dp,
                    bottomEnd = borderBottom.dp
                )
            )
            .clickable(
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Icon(
            painter = painterResource(painterResource),
            contentDescription = text,
            tint = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Spacer(Modifier.width(16.dp))
        Text(text)
    }
    Spacer(Modifier.height(3.dp))
}