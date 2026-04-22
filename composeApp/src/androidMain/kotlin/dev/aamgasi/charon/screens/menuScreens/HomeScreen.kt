package dev.aamgasi.charon.screens.menuScreens

import BigButton
import GroupProfileComponent
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.TokenStorageAndroid
import dev.aamgasi.charon.components.ProfileComponent
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.conversation.Conversation
import dev.aamgasi.charon.model.user.user.User
import kotlinx.coroutines.launch
import kotlinx.datetime.*
import kotlin.time.DurationUnit
import kotlin.time.ExperimentalTime
import kotlin.time.toDuration
import kotlin.time.toJavaInstant

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HomeScreenAndroid(navController: NavController, vm: MVVM, context: Context) {

    val conversations by vm.conversations.collectAsState(emptyList())
    val groupChats by vm.groupChats.collectAsState(emptyList())
    val aiConversation by vm.aiConversation.collectAsState(null)
    val currentUser by vm.currentUser.collectAsState()
    val currentTab by vm.currentTab.collectAsState()
    val tokenStorage = TokenStorageAndroid(context)
    val scope = rememberCoroutineScope()

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp

    val webSocket by vm.webSocket.collectAsState()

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

    LaunchedEffect(Unit) {
        val token = tokenStorage.getToken()
        if (token != null){
            vm.getCurrentUser(token)
            vm.getConversations(token)
            vm.getGroupChats(token)
            vm.getNotifications(token)
            vm.getMutedChats(token)
            vm.getBlockedChats(token)
            vm.getArchiveChats(token)
            vm.getAiConversation(token)
        }else{
            tokenStorage.clearToken()
            navController.navigate("login") {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(webSocket) {
        webSocket?.conversationUpdates?.collect { conversation ->
            vm.updateChats(conversation)
        }
    }

    Scaffold (
        modifier = Modifier.background(color = MaterialTheme.colorScheme.primary),
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = MaterialTheme.colorScheme.primary)
                    .padding(top = 10.dp)
                    .navigationBarsPadding()
                    .background(
                        shape = RoundedCornerShape(
                            topStart = 32.dp,
                            topEnd = 32.dp,
                            bottomStart = 0.dp,
                            bottomEnd = 0.dp
                        ), color = MaterialTheme.colorScheme.primaryContainer
                    ),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BubbleIconButton(
                    icon = painterResource(id = R.drawable.invite_icon),
                    description = "Conversations",
                    onClick = { }
                )
                BubbleIconButton(
                    icon = painterResource(id = R.drawable.one_on_one_icon),
                    description = "Conversations",
                    selected = currentTab == "Conversations",
                    onClick = {
                        scope.launch {
                            val token = tokenStorage.getToken()
                            vm.setCurrentTab("Conversations")
                            if (token != null) {
                                vm.getConversations(token)
                            } else {
                                navController.navigate("login") {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                )
                BigButton(
                    modifier = Modifier.size(75.dp).offset {
                        IntOffset(0, (-0.1f * screenHeight).toInt())
                                                           },
                    onClick = {
                        navController.navigate("aiConversation")
                              },
                    drawable = R.drawable.ai,
                    description = "AI",
                    available = !(aiConversation == null || currentUser == null)
                    )
                BubbleIconButton(
                    icon = painterResource(id = R.drawable.group_icon),
                    description = "Group Chats",
                    selected = currentTab == "Group Chats",
                    onClick = {
                        scope.launch {
                            val token = tokenStorage.getToken()
                            vm.setCurrentTab("Group Chats")
                            if (token != null) {
                                vm.getGroupChats(token)
                            } else {
                                navController.navigate("login") {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                )
                BubbleIconButton(
                    icon = painterResource(id = R.drawable.group_icon),
                    description = "GroupChatCreator",
                    onClick = {
                        navController.navigate("groupChatCreator")
                    }
                )
            }
        }
    ){ innerPadding ->

        Column(
            Modifier
                .padding(innerPadding)
                .fillMaxHeight()
                .background(color = MaterialTheme.colorScheme.primary)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(
                            topStart = 0.dp,
                            topEnd = 0.dp,
                            bottomStart = 32.dp,
                            bottomEnd = 32.dp
                        )
                    )
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 32.dp, vertical = 16.dp)
                    .padding(top=16.dp ,bottom = 16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(30.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                            Icon(
                                modifier = Modifier.size(40.dp).clickable(onClick={navController.navigate("invitations")}),
                                painter = painterResource(R.drawable.invite_icon),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                contentDescription = "Charon"
                            )
                            Icon(
                                modifier = Modifier.size(64.dp),
                                painter = painterResource(R.drawable.charonlogoblack),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                contentDescription = "Charon"
                            )
                            AsyncImage(
                                model = currentUser?.avatar ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                                contentDescription = "Profile",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = {navController.navigate("userSettings")}),
                                contentScale = ContentScale.Crop
                            )
                    }

//                    Row(
//                        modifier = Modifier.fillMaxWidth(),
//                        horizontalArrangement = Arrangement.SpaceEvenly,
//                        verticalAlignment = Alignment.CenterVertically
//                    ) {
//                        BubbleIconButton(
//                            icon = painterResource(id = R.drawable.one_on_one_icon),
//                            description = "Conversations",
//                            selected = currentTab == "Conversations",
//                            onClick = {
//                                scope.launch {
//                                    val token = tokenStorage.getToken()
//                                    vm.setCurrentTab("Conversations")
//                                    if (token != null) {
//                                        vm.getConversations(token)
//                                    } else {
//                                        navController.navigate("login") {
//                                            popUpTo(0) { inclusive = true }
//                                            launchSingleTop = true
//                                        }
//                                    }
//                                }
//                            }
//                        )
//                        BubbleIconButton(
//                            icon = painterResource(id = R.drawable.group_icon),
//                            description = "Group Chats",
//                            selected = currentTab == "Group Chats",
//                            onClick = {
//                                scope.launch {
//                                    val token = tokenStorage.getToken()
//                                    vm.setCurrentTab("Group Chats")
//                                    if (token != null) {
//                                        vm.getGroupChats(token)
//                                    } else {
//                                        navController.navigate("login") {
//                                            popUpTo(0) { inclusive = true }
//                                            launchSingleTop = true
//                                        }
//                                    }
//                                }
//                            }
//                        )
//                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 16.dp)
                    .background(color = MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = currentTab,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = TextUnit(value = 7.0F, type = TextUnitType.Em)
                    )
                }

                LazyColumn(
                    reverseLayout = true,
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    val listToShow = if (currentTab == "Group Chats") groupChats else conversations
                    items(listToShow) { conversationRecord ->
                        if (currentTab == "Group Chats"){
                            GroupChatRecord(currentUser!!,conversationRecord,navController , {
                                selectedGroup = conversationRecord
                                showGroup = true
                            })
                        }else{
                            ConversationRecord(currentUser!!,conversationRecord,navController, {
                                val friend = conversationRecord.participants.first{ it.id != currentUser!!.id}
                                selectedProfile = friend
                                showProfile = true
                            })
                        }
                    }
                }
            }
        }
    }
}
@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalTime::class)
@Composable
fun ConversationRecord(
    currentUser: User,
    conversation: Conversation,
    navController: NavController,
    profileOnClick : () -> Unit
) {
    var lastMessage = conversation.lastMessage?.let { msg ->
        val fullText = "${msg.senderInfo.username}: ${msg.content}"
        if (fullText.length > 25) {
            fullText.take(25) + "..."
        } else {
            fullText
        }
    } ?: ""
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clickable {
                navController.navigate(
                    "conversation/${conversation.id}/${Uri.encode(conversation.name)}"
                )
            }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AsyncImage(
            model = conversation.avatar ?: (conversation.participants.find { it.id != currentUser.id }?.avatar) ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
            contentDescription = "Conversation Avatar",
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    onClick = profileOnClick
                ),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            conversation.participants
                .find { it.id != currentUser.id }
                ?.username
                ?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

            Spacer(modifier = Modifier.height(4.dp))

            val agoText = conversation.modification?.let {
                timeAgo(it.toJavaInstant().toKotlinInstant())
            } ?: ""

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween){
                Text(
                    text = lastMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = agoText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalTime::class)
@Composable
fun GroupChatRecord(
    currentUser: User,
    conversation: Conversation,
    navController: NavController,
    groupOnClick : () -> Unit
) {
    var lastMessage = conversation.lastMessage?.let { msg ->
        val fullText = "${msg.senderInfo.username}: ${msg.content}"
        if (fullText.length > 25) {
            fullText.take(25) + "..."
        } else {
            fullText
        }
    } ?: ""
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clickable {
                navController.navigate(
                    "conversation/${conversation.id}/${Uri.encode(conversation.name)}"
                )
            }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AsyncImage(
            model = conversation.avatar
                    ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noconvo_bhuvp6.png",
            contentDescription = "Group Avatar",
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = groupOnClick),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Nazwa grupy
            Text(
                text = conversation.name ?: "Unnamed Group",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                conversation.participants
                    .filter { it.id != currentUser.id }
                    .take(5)
                    .forEach { participant ->
                        AsyncImage(
                            model = participant.avatar
                                ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                            contentDescription = "Participant Avatar",
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }

                if (conversation.participants.size > 6) {
                    Text("+${conversation.participants.size - 5}", style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val agoText = conversation.modification?.let {
                timeAgo(it.toJavaInstant().toKotlinInstant())
            } ?: ""

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween){
                Text(
                    text = lastMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = agoText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


@Composable
fun BubbleIconButton(
    icon: Painter,
    description: String,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val backgroundColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(MaterialTheme.shapes.large)
            .background(backgroundColor)
            .padding(4.dp)
    ) {
        Icon(
            painter = icon,
            contentDescription = description,
            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
fun timeAgo(instant: Instant): String {
    val now = Clock.System.now()
    val duration = now - instant

    return when {
        duration < 1.toDuration(DurationUnit.MINUTES) -> "just now"
        duration < 60.toDuration(DurationUnit.MINUTES) -> "${duration.inWholeMinutes} minutes ago"
        duration < 24.toDuration(DurationUnit.HOURS) -> "${duration.inWholeHours} hours ago"
        duration < 7.toDuration(DurationUnit.DAYS) -> "${duration.inWholeDays} days ago"
        else -> {
            val dateTime = instant.toLocalDateTime(TimeZone.currentSystemDefault())
            String.format(
                "%02d:%02d %02d.%02d.%04d",
                dateTime.hour,
                dateTime.minute,
                dateTime.dayOfMonth,
                dateTime.monthNumber,
                dateTime.year
            )
        }
    }
}
