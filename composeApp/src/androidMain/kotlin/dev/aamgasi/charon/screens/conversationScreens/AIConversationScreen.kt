package dev.aamgasi.charon.screens.conversationScreens

import android.content.Context
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import charon.model.conversation.message.ModelPersonality
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.TokenStorageAndroid
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.conversation.message.Action
import dev.aamgasi.charon.model.conversation.message.MessageDto
import dev.aamgasi.charon.screens.menuScreens.timeAgo
import kotlinx.coroutines.launch
import kotlinx.datetime.toKotlinInstant
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlin.time.toJavaInstant


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIConversationScreen(
    vm: MVVM,
    navController: NavController,
    context: Context
) {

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
    val conversation = vm.aiConversation.collectAsState().value ?: return
    val personality by vm.selectedPersonality.collectAsState()

    var thinkingMessage by remember { mutableStateOf(personality.name + " is thinking") }

    var isThinking by remember {mutableStateOf(false)}

    var expanded by remember { mutableStateOf(false) }

    val resource = when (personality) {
        ModelPersonality.CLANK -> R.drawable.ai
        ModelPersonality.JIMMY -> R.drawable.jimmy
        ModelPersonality.OZZY -> R.drawable.ozzy
    }

    val subscribed by vm.subscribed.collectAsState()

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
                    user.bio ?: "",
                    user.status!!
                )
            }?.let { senderInfo ->
                vm.webSocketSubscribe(conversation.id, senderInfo)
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

    LaunchedEffect(Unit) {
        val token = tokenStorage.getToken()
        if (token.isNullOrEmpty()) {
            navController.navigate("login")
        } else {
            vm.setIsEnd(false)
            vm.getCurrentConversation(token, conversation.id)
            println("current conversation ->>>>>>>> ${conversation}")
        }
    }

    LaunchedEffect(webSocket, conversation.id) {
        webSocket?.messages?.collect { msg ->
            if(msg.action.name == Action.THINKING.name){
                isThinking = true
            }
            if (msg.action.name == Action.STILLTHINKING.name && msg.conversationId == conversation.id) {
                isThinking = true
                thinkingMessage = "Still thinking, please be patient..."
            }
            if(msg.action.name == Action.AIRESPONSE.name && msg.conversationId == conversation.id){
                isThinking = false
                vm.addIncomingMessage(msg)
            }
            if (msg.action.name == Action.PROMPT.name && msg.conversationId == conversation.id) {
                vm.addIncomingMessage(msg)
            }
            if (msg.action.name == Action.ERROR.name && msg.conversationId == conversation.id) {
                vm.addIncomingMessage(msg)
            }
        }
    }

    LaunchedEffect(messages) {
        incommingMessages.clear()
        incommingMessages.addAll(messages)
        if (listState.firstVisibleItemIndex <= 3) {
            listState.animateScrollToItem(index = 0)
        }
    }

    DisposableEffect(conversation.id) {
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
                vm.webSocketSubscribe(conversation.id, senderInfo)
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
                    vm.webSocketUnsubscribe(conversation.id, senderInfo)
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
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(onClick = { expanded = !expanded }),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(40.dp),
                                painter = painterResource(resource),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                contentDescription = "Ai Avatar"
                            )
                            Spacer(Modifier.width(24.dp))
                            Text(personality.name)

                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                (ModelPersonality.entries - personality).forEach {
                                    DropdownMenuItem(
                                        text = { Text(it.name) },
                                        leadingIcon = {
                                            Icon(
                                                modifier = Modifier
                                                    .padding(end = 4.dp)
                                                    .size(40.dp),
                                                painter = when(it){
                                                    ModelPersonality.CLANK -> painterResource(R.drawable.ai)
                                                    ModelPersonality.JIMMY -> painterResource(R.drawable.jimmy)
                                                    ModelPersonality.OZZY -> painterResource(R.drawable.ozzy)
                                                },
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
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
                    }
                }
            )
        },

        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(top = 8.dp)
                    .padding(horizontal = 8.dp)
                    .imePadding()
            ) {
                Row(
                    Modifier
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = messageText,
                        onValueChange = {
                            if (it.length <= 256) {
                                messageText = it
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(24.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        textStyle = LocalTextStyle.current.copy(
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 16.sp
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.onPrimary),
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (messageText.isEmpty()) {
                                    Text(
                                        text = "Type a message...",
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f),
                                        fontSize = 16.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            scope.launch {
                                val token = tokenStorage.getToken()
                                if (messageText.isNotBlank() && !token.isNullOrEmpty()) {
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
                                            vm.webSocketSendPrompt(
                                                conversation.id,
                                                messageText.trim(),
                                                senderInfo = it,
                                                personality = personality
                                            )
                                            listState.animateScrollToItem(0)
                                        }
                                    }
                                    messageText = ""
                                }
                            }
                        },
                    ) {
                        Icon(
                            painterResource(R.drawable.send_icon),
                            contentDescription = "Send",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }


    ) { innerPadding ->

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(if (isSystemInDarkTheme()) darken(MaterialTheme.colorScheme.secondary,0.9f) else brighten(MaterialTheme.colorScheme.secondary,0.45f))
                .padding(innerPadding),
            reverseLayout = true
        ) {
            if(isThinking){
                stickyHeader {
                    Row (modifier = Modifier.fillMaxWidth().height(50.dp).background(MaterialTheme.colorScheme.onPrimary).padding(8.dp), verticalAlignment = Alignment.CenterVertically){
                        Text(thinkingMessage, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            itemsIndexed(incommingMessages) { index, message ->
                println(message.action)
                if(message.action.name == Action.ERROR.name){
                    Row(
                        Modifier.fillMaxWidth().height(60.dp).background(Color.Red.copy(alpha = 0.5f)).padding(20.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically,
                    ){
                        Icon(
                            imageVector = Icons.Default.Warning,
                            tint = Color.Red.copy(alpha = 0.7f),
                            contentDescription = "Back"
                        )
                        Text(message.content, color = Color.Red.copy(alpha=0.7f) , fontWeight = FontWeight.Bold)
                    }
                }else if(message.action.name == Action.PROMPT.name){
                    MessageItem(message, currentUser?.id, context)
                }else if(message.action.name == Action.AIRESPONSE.name){
                    AIMessageItem(message,context)
                }

                if (index == (messages.lastIndex - 5) && !isLoadingMore && incommingMessages.size >= 32 && !isEnd) {
                    scope.launch {
                        val token = tokenStorage.getToken()
                        if (token.isNullOrEmpty()) {
                            navController.navigate("login")
                        } else {
                            vm.updateConversationMessages(token, conversation.id, messages.last().id)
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
fun AIMessageItem(message: MessageDto, context: Context) {

    val resource = when(message.personality) {
        ModelPersonality.CLANK -> R.drawable.ai
        ModelPersonality.JIMMY -> R.drawable.jimmy
        ModelPersonality.OZZY -> R.drawable.ozzy
        else -> R.drawable.ai
    }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.Start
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
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .size(40.dp),
                                        painter = painterResource(resource),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        contentDescription = "Ai Avatar"
                                    )
                                    Spacer(Modifier.width(8.dp))

                                Text(
                                    text = message.personality?.name ?: "Ai",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(bottom = 2.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                Modifier.background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(16.dp)
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    TextMessageContent(message, false)
                                }
                            }
                        }
                    }
                    val time = message.timestamp ?: Instant.DISTANT_FUTURE
                    Text(
                        text = timeAgo(time.toJavaInstant().toKotlinInstant()),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    )
                }
            }
        }
}