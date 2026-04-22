package dev.aamgasi.charon.screens.conversationScreens

import GroupProfileComponent
import MessageType
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import charon.model.conversation.message.ModelPersonality
import coil.compose.AsyncImage
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.TokenStorageAndroid
import dev.aamgasi.charon.components.ProfileComponent
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.conversation.Conversation
import dev.aamgasi.charon.model.conversation.ConversationType
import dev.aamgasi.charon.model.conversation.message.Action
import dev.aamgasi.charon.model.conversation.message.MessageDto
import dev.aamgasi.charon.model.user.Status
import dev.aamgasi.charon.screens.menuScreens.timeAgo
import dev.aamgasi.charon.util.ImageFromUrl
import kotlinx.coroutines.*
import kotlinx.datetime.toKotlinInstant
import java.net.HttpURLConnection
import java.net.URL
import kotlin.time.ExperimentalTime
import kotlin.time.toJavaInstant


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    vm: MVVM,
    navController: NavController,
    conversationId: String,
    conversationName: String,
    context: Context
) {
    //Conversations and GroupChats
    val messages by vm.currentConversationMessages.collectAsState()
    val currentUser by vm.currentUser.collectAsState()
    val isLoadingMore by vm.isLoading.collectAsState()
    var messageText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val tokenStorage = TokenStorageAndroid(context)
    val webSocket by vm.webSocket.collectAsState()
    val incommingMessages = remember { mutableStateListOf<MessageDto>() }
    val isEnd by vm.isEnd.collectAsState()
    val listState = rememberLazyListState()
    val conversation by vm.currentConversation.collectAsState()
    val subscribed by vm.subscribed.collectAsState()

    //PromptMode
    val personality by vm.selectedPersonality.collectAsState(ModelPersonality.CLANK)
    var promptMode by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var isThinking by remember { mutableStateOf(false) }
    var thinkingMessage by remember { mutableStateOf(personality.name + " is thinking") }
    val resource = when (personality) {
        ModelPersonality.CLANK -> R.drawable.ai
        ModelPersonality.JIMMY -> R.drawable.jimmy
        ModelPersonality.OZZY -> R.drawable.ozzy
    }

    var showProfile by remember { mutableStateOf(false) }
    var showGroup by remember { mutableStateOf(false) }

    var selectedProfile by remember { mutableStateOf<UserInfo?>(null) }
    var selectedGroup by remember { mutableStateOf<Conversation?>(null) }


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

    if (showGroup && selectedGroup != null) {
        GroupProfileComponent(conversation = selectedGroup!!, vm, context, navController, tokenStorage) {
            showGroup = false
        }
    }

    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }


    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        selectedImageUris = uris
    }

    LaunchedEffect(Unit) {
        val token = tokenStorage.getToken()
        if (token.isNullOrEmpty()) {
            tokenStorage.clearToken()
                navController.navigate("login") {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
        } else {
            vm.setIsEnd(false)
            vm.getCurrentConversation(token, conversationId)
            println("current conversation ->>>>>>>> ${conversation}")
        }
    }


    LaunchedEffect (subscribed){
        if (!subscribed){
            val token = tokenStorage.getToken()
            if(token != null){
                currentUser?.let { user ->
            user.username?.let {
                UserInfo(
                    user.id,
                    it,
                    user.avatar
                        ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                    user.bio,
                    user.status!!
                )
            }?.let { senderInfo ->
                vm.webSocketSubscribe(conversationId, senderInfo)
            }
        }
            }else{
                tokenStorage.clearToken()
                navController.navigate("login") {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    LaunchedEffect(webSocket, conversationId) {
        webSocket?.messages?.collect { msg ->
            if (msg.action == Action.STATUS_UPDATE) {
                var user: UserInfo? = conversation?.participants?.firstOrNull { user -> user.id == msg.senderInfo.id }
                if (user != null) {
                    vm.updateUserStatus(user.id, Status.valueOf(msg.content))
                }
            }else if (msg.action == Action.PARTICIPANTS_JOIN || msg.action == Action.PARTICIPANTS_LEAVE) {
                val token = tokenStorage.getToken()
                if (token != null) {
                    vm.getCurrentConversation(token, conversationId)
                }
            }else if (msg.action == Action.MESSAGE){
                if (msg.conversationId == conversationId) {
                    vm.addIncomingMessage(msg)
                }
            }else if(msg.action.name == Action.THINKING.name){
                isThinking = true
            }else if (msg.action.name == Action.STILLTHINKING.name && msg.conversationId == conversationId) {
                isThinking = true
                thinkingMessage = "Still thinking, please be patient..."
            }else if(msg.action.name == Action.AIRESPONSE.name && msg.conversationId == conversationId){
                isThinking = false
                vm.addIncomingMessage(msg)
            }else if (msg.action.name == Action.PROMPT.name && msg.conversationId == conversationId) {
                vm.addIncomingMessage(msg)
            }
        }
    }
    LaunchedEffect(conversationId) {
        vm.clearCurrentConversation()
        val token = tokenStorage.getToken()
        if (token.isNullOrEmpty()) {
            tokenStorage.clearToken()
                navController.navigate("login") {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
        } else {
            vm.setIsEnd(false)
            vm.getCurrentConversation(token, conversationId)
        }
    }


    LaunchedEffect(messages) {
        incommingMessages.clear()
        incommingMessages.addAll(messages)
        if (listState.firstVisibleItemIndex <= 3) {
            listState.animateScrollToItem(index = 0)
        }
    }



    DisposableEffect(conversationId) {
        currentUser?.let { user ->
            user.username?.let {
                UserInfo(
                    user.id,
                    it,
                    user.avatar
                        ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                    user.bio ?: "",
                    user.status!!
                )
            }?.let { senderInfo ->
                vm.webSocketSubscribe(conversationId, senderInfo)
            }
        }

        onDispose {
            currentUser?.let { user ->
                user.username?.let {
                    UserInfo(
                        user.id,
                        it,
                        user.avatar
                            ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                        user.bio ?: "",
                        user.status!!
                    )
                }?.let { senderInfo ->
                    vm.webSocketUnsubscribe(conversationId, senderInfo)
                }
            }
            vm.clearCurrentMessages()
        }
    }
    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        modifier = Modifier
            .navigationBarsPadding(),
        topBar = {
            TopAppBar(
                scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                title = {
                    if (conversation == null || currentUser == null) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(40.dp)
                                    .clickable(onClick = { navController.popBackStack() }),
                                painter = painterResource(R.drawable.back),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                contentDescription = "Back"
                            )
                            Spacer(Modifier.width(18.dp))
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                        return@TopAppBar
                    }
                    if (conversation?.type.toString() == "GROUP") {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(40.dp)
                                    .clickable(onClick = { navController.popBackStack() }),
                                painter = painterResource(R.drawable.back),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                contentDescription = "Back"
                            )

                            Spacer(Modifier.width(18.dp))
                            Box(
                                Modifier
                                    .size(50.dp)
                                    .clickable(
                                        onClick = {
                                            selectedGroup = conversation
                                            showGroup = true
                                        }
                                    )

                            ) {
                                AsyncImage(
                                    model = conversation?.avatar
                                        ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noconvo_bhuvp6.png",
                                    contentDescription = "avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Spacer(Modifier.width(24.dp))
                            Text(conversationName)


                        }
                    } else {
                        val otherUser = conversation?.participants?.find { it.id != currentUser!!.id }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(40.dp)
                                    .clickable(onClick = { navController.popBackStack() }),
                                painter = painterResource(R.drawable.back),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                contentDescription = "Back"
                            )
                            Spacer(Modifier.width(18.dp))
                            Box(
                                Modifier
                                    .size(50.dp)
                                    .clickable(
                                        onClick = {
                                            val friend = conversation!!.participants.first { it.id != currentUser!!.id }
                                            selectedProfile = friend
                                            showProfile = true
                                        }
                                    )) {
                                AsyncImage(
                                    model = otherUser?.avatar
                                        ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                                    contentDescription = "avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Box(
                                    Modifier
                                        .size(12.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(if (otherUser?.status == Status.ONLINE) Color.Green else Color.Gray)
                                        .border(2.dp, Color.White, CircleShape)
                                )
                            }
                            Spacer(Modifier.width(24.dp))
                            Text(otherUser?.username ?: conversationName)
                        }
                    }
                }
            )
        },
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(if (!promptMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary)
                    .padding(top = 8.dp)
                    .padding(horizontal = 8.dp)
                    .padding(end = 16.dp)
                    .imePadding()
            ) {
                Row(
                    Modifier
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            promptMode = !promptMode
                            selectedImageUris = emptyList()
                        }
                    ) {
                        Icon(
                            modifier = Modifier.size(50.dp),
                            painter = painterResource(id = R.drawable.charonlogoblack),
                            contentDescription = "PromptMode",
                            tint = if (!promptMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                        )
                    }
                    if(promptMode){
                        IconButton(onClick = { expanded = !expanded }) {
                            Icon(
                                modifier = Modifier.size(50.dp),
                                painter = painterResource(resource),
                                contentDescription = "Show Menu",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            offset = DpOffset(x = 48.dp, y = 0.dp),
                            modifier = Modifier
                                .width(50.dp)
                                .background(MaterialTheme.colorScheme.onPrimary),
                            shadowElevation = 0.dp,
                            border = BorderStroke(0.dp, MaterialTheme.colorScheme.onPrimary),
                            shape = RectangleShape
                        ) {
                            (ModelPersonality.entries - personality).forEach {
                                DropdownMenuItem(
                                    text = {
                                        Icon(
                                            modifier = Modifier
                                                .size(40.dp),
                                            painter = when(it){
                                                ModelPersonality.CLANK -> painterResource(R.drawable.ai)
                                                ModelPersonality.JIMMY -> painterResource(R.drawable.jimmy)
                                                ModelPersonality.OZZY -> painterResource(R.drawable.ozzy)
                                            },
                                            tint = MaterialTheme.colorScheme.primary,
                                            contentDescription = "Ai Avatar"
                                        )
                                    },
                                    onClick = {
                                        vm.changePersonality(it)
                                        expanded = false
                                    }
                                )
                            }
                        }

                    }

                    if (!promptMode) {
                        IconButton(
                            onClick = {
                                launcher.launch(PickVisualMediaRequest(mediaType = ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(
                                modifier = Modifier.size(30.dp),
                                painter = painterResource(id = R.drawable.gallery_icon),
                                contentDescription = "ImagePicker",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    BasicTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        modifier = Modifier
                            .weight(2f)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .background(
                                color = if (!promptMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(24.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (!promptMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        textStyle = LocalTextStyle.current.copy(
                            color = if (!promptMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            fontSize = 16.sp
                        ),
                        maxLines = 3,
                        cursorBrush = SolidColor(if (!promptMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (messageText.isEmpty()) {
                                    Text(
                                        text = if(!promptMode) "Type a message..." else "Ask " + personality.name,
                                        color = if (!promptMode) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary.copy(
                                            alpha = 0.5f
                                        ),
                                        fontSize = 16.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    IconButton(
                        onClick = {
                            scope.launch {
                                val token = tokenStorage.getToken()
                                if (!promptMode) {
                                    if (messageText.isNotBlank() && !token.isNullOrEmpty()) {

                                        if (selectedImageUris.isNotEmpty()) {
                                            currentUser!!.username?.let {
                                                UserInfo(
                                                    currentUser!!.id,
                                                    it,
                                                    currentUser!!.avatar
                                                        ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                                                    currentUser!!.bio ?: "",
                                                    currentUser!!.status!!
                                                )
                                            }?.let {
                                                vm.webSocketSendImageMessage(
                                                    context, conversationId,
                                                    it, messageText.trim(), token, selectedImageUris
                                                )
                                                listState.animateScrollToItem(0)
                                            }
                                            messageText = ""
                                            selectedImageUris = emptyList()
                                        } else {
                                            currentUser?.let { user ->
                                                user.username?.let {
                                                    UserInfo(
                                                        user.id,
                                                        it,
                                                        user.avatar
                                                            ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                                                        user.bio ?: "",
                                                        user.status!!
                                                    )
                                                }?.let {
                                                    vm.webSocketSendMsg(
                                                        conversationId,
                                                        messageText.trim(),
                                                        senderInfo = it
                                                    )
                                                    listState.animateScrollToItem(0)
                                                }
                                            }
                                            messageText = ""
                                        }
                                    } else if (messageText.isBlank() && selectedImageUris.isNotEmpty() && !token.isNullOrEmpty()) {
                                        currentUser!!.username?.let {
                                            UserInfo(
                                                currentUser!!.id,
                                                it,
                                                currentUser!!.avatar
                                                    ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                                                currentUser!!.bio ?: "",
                                                currentUser!!.status!!
                                            )
                                        }?.let {
                                            vm.webSocketSendImages(
                                                context, conversationId,
                                                it, token, selectedImageUris
                                            )
                                            listState.animateScrollToItem(0)
                                        }
                                        selectedImageUris = emptyList()
                                    }
                                }else{
                                    if (messageText.isNotBlank() && !token.isNullOrEmpty()) {
                                        currentUser!!.username?.let {
                                            UserInfo(
                                                currentUser!!.id,
                                                it,
                                                currentUser!!.avatar
                                                    ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                                                currentUser!!.bio ?: "",
                                                currentUser!!.status!!
                                            )
                                        }?.let {
                                            vm.webSocketSendPrompt(conversationId,messageText.trim(),it,personality)
                                            listState.animateScrollToItem(0)
                                        }
                                    }
                                    messageText = ""
                                }
                            }
                        },
                    ) {
                        Icon(
                            modifier = Modifier.size(30.dp),
                            painter = painterResource(R.drawable.send_icon),
                            contentDescription = "Send",
                            tint = if (!promptMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                LazyRow(
                    Modifier.padding(top = 12.dp)
                ) {
                    items(selectedImageUris) { image ->
                        ImageFromUrl(modifier = Modifier.clickable(onClick = {
                            selectedImageUris = selectedImageUris.minus(image)
                        }), url = image.toString(), height = 75, width = 75)
                    }
                }
            }
        }
    ) { paddingValues ->

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isSystemInDarkTheme()) darken(MaterialTheme.colorScheme.secondary, 0.9f) else brighten(
                        MaterialTheme.colorScheme.secondary,
                        0.45f
                    )
                )
                .padding(paddingValues),
            reverseLayout = true
        ) {
            if(isThinking){
                stickyHeader {
                    Row (Modifier.fillMaxWidth().height(50.dp).background(MaterialTheme.colorScheme.onPrimary).padding(8.dp)){
                        Text(personality.name + " is thinking", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (conversation?.type.toString() == "GROUP") {
                stickyHeader {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(darken(MaterialTheme.colorScheme.primaryContainer, 0.2f))
                            .padding(5.dp)
                    ) {
                        items(conversation?.participants?.toList()?.sortedBy { it.status != Status.ONLINE }
                            ?: emptyList()) { participant ->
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
                                    contentDescription = "avatar",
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
                }
            }
            itemsIndexed(incommingMessages) { index, message ->
                println(message.action)
                if (message.action.name == Action.PARTICIPANTS_JOIN.name || message.action.name == Action.PARTICIPANTS_LEAVE.name) {
                    val parsedMessage = message.content.split(";")
                    Text(
                        if (message.action.name == Action.PARTICIPANTS_JOIN.name) (parsedMessage[0] + " added " + parsedMessage[1] + " to " + conversation!!.name) else (parsedMessage[0] + " left " + conversation!!.name),
                        fontSize = 10.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)
                    )
                } else if (message.action.name == Action.ERROR.name) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .background(Color.Red.copy(alpha = 0.5f))
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            tint = Color.Red.copy(alpha = 0.7f),
                            contentDescription = "Back"
                        )
                        Text(message.content, color = Color.Red.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                    }
                } else if (message.action.name == Action.MESSAGE.name || message.action.name == Action.PROMPT.name) {
                    MessageItem(message, currentUser?.id, context)
                }else if (message.action.name == Action.AIRESPONSE.name) {
                    AIMessageItem(message, context)
                }

                if (index == (messages.lastIndex - 5) && !isLoadingMore && incommingMessages.size >= 32 && !isEnd) {
                    scope.launch {
                        val token = tokenStorage.getToken()
                        if (token.isNullOrEmpty()) {
                            navController.navigate("login")
                        } else {
                            vm.updateConversationMessages(token, conversationId, messages.last().id)
                        }
                    }
                }
            }
            item {
                if (isLoadingMore) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalAnimationApi::class, ExperimentalTime::class)
@Composable
fun MessageItem(message: MessageDto, currentUserId: String?, context: Context) {
    val isOwnMessage = message.senderInfo.id == currentUserId

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (isOwnMessage) Arrangement.End else Arrangement.Start,
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .padding(horizontal = 8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(Color.Transparent)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = if (isOwnMessage) Alignment.End else Alignment.Start
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (!isOwnMessage) {
                                AsyncImage(
                                    model = message.senderInfo.avatar
                                        ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                                    contentDescription = "avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            if(isOwnMessage && message.action.name == Action.PROMPT.name){
                                Icon(
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .size(20.dp),
                                    painter = when(message.personality?.name){
                                        ModelPersonality.JIMMY.name -> painterResource(R.drawable.jimmy)
                                        ModelPersonality.OZZY.name -> painterResource(R.drawable.ozzy)
                                        else -> painterResource(R.drawable.ai)
                                    },
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    contentDescription = "Ai Avatar"
                                )
                            }
                            Text(
                                text = message.senderInfo.username,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                modifier = Modifier.padding(bottom = 2.dp),
                                fontWeight = FontWeight.Bold
                            )
                            if(!isOwnMessage && message.action.name == Action.PROMPT.name){
                                Icon(
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .size(20.dp),
                                    painter = when(message.personality){
                                        ModelPersonality.JIMMY -> painterResource(R.drawable.jimmy)
                                        ModelPersonality.OZZY -> painterResource(R.drawable.ozzy)
                                        else -> painterResource(R.drawable.ai)
                                    },
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    contentDescription = "Ai Avatar"
                                )
                            }
                            if (isOwnMessage) {
                                Spacer(Modifier.width(8.dp))
                                AsyncImage(
                                    model = message.senderInfo.avatar
                                        ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                        Box(
                            Modifier.background(
                                if (isOwnMessage) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(16.dp)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                when (message.type) {
                                    MessageType.TEXT -> TextMessageContent(message, isOwnMessage)
                                    MessageType.IMAGE -> ImageMessageContent(message, context)
                                    MessageType.TEXT_AND_IMAGE -> {
                                        TextMessageContent(message, isOwnMessage)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        ImageMessageContent(message, context)
                                    }
                                }
                            }
                        }
                    }
                }
                    Text(
                        text = timeAgo(message.timestamp!!.toJavaInstant().toKotlinInstant()),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        textAlign = if (isOwnMessage) TextAlign.End else TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    )

            }
        }
    }
}

fun saveImageToGallery(
    context: Context,
    bitmap: Bitmap,
    displayName: String = "image_${System.currentTimeMillis()}.jpg"
) {
    val contentValues = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.IS_PENDING, 1)
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Charon")
    }

    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

    uri?.let {
        resolver.openOutputStream(it)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
        }

        contentValues.clear()
        contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, contentValues, null, null)
    } ?: run {
        Log.e("SaveImage", "Nie udało się utworzyć URI do zapisu")
    }
}

fun downloadAndSaveImage(context: Context, imageUrl: String) {
    CoroutineScope(Dispatchers.IO).launch {
        try {
            val url = URL(imageUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.doInput = true
            connection.connect()
            val inputStream = connection.inputStream
            val bitmap = BitmapFactory.decodeStream(inputStream)

            withContext(Dispatchers.Main) {
                saveImageToGallery(context, bitmap)
            }

            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Image Saved Successfully", Toast.LENGTH_SHORT).show()
            }

        } catch (e: Exception) {
            Log.e("ImageDownload", "Błąd pobierania: ${e.localizedMessage}")
        }
    }
}

fun darken(color: Color, factor: Float): Color {
    return Color(
        red = color.red * (1 - factor),
        green = color.green * (1 - factor),
        blue = color.blue * (1 - factor),
        alpha = color.alpha
    )
}

fun brighten(color: Color, factor: Float): Color {
    return Color(
        red = (color.red + factor).coerceIn(0f, 1f),
        green = (color.green + factor).coerceIn(0f, 1f),
        blue = (color.blue + factor).coerceIn(0f, 1f),
        alpha = color.alpha
    )
}


@Composable
fun TextMessageContent(message: MessageDto, isOwnMessage: Boolean) {
    Text(
        text = message.content,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isOwnMessage) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
    )
}

@Composable
private fun ImageMessageContent(message: MessageDto, context: Context) {
    val attachments = message.attachments
    if (attachments == null) return
    if (attachments.isEmpty()) return
    var expandedImageUrl by remember { mutableStateOf<String?>(null) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(
            if (attachments.size >= 3) 3 else attachments.size
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 300.dp)
            .padding(top = 8.dp),
        userScrollEnabled = false,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(attachments) { attachment ->
            ImageFromUrl(
                url = attachment.url,
                modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = { expandedImageUrl = attachment.url })
            )
        }
    }
    if (expandedImageUrl != null) {
        Dialog(onDismissRequest = { expandedImageUrl = null }) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.8f))
                    .clickable { expandedImageUrl = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = expandedImageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit
                )

                IconButton(
                    onClick = {
                        downloadAndSaveImage(context, expandedImageUrl!!)
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.download),
                        contentDescription = "Download Image",
                        tint = Color.White
                    )
                }
            }
        }
    }
}