package dev.aamgasi.charon.screens.menuScreens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.TokenStorageAndroid
import dev.aamgasi.charon.model.Friendship.FriendshipDTO
import dev.aamgasi.charon.model.user.user.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvitationScreen(
    vm: MVVM,
    navController: NavController,
    tokenStorage: TokenStorageAndroid
) {
    val clipboardManager = LocalClipboardManager.current
    val invitationsSent by vm.invitationsSent.collectAsState(emptyList())
    val invitationsReceived by vm.invitationsReceived.collectAsState(emptyList())
    val currentUser by vm.currentUser.collectAsState()
    val scope = rememberCoroutineScope()
    var inviteSignature by remember { mutableStateOf("") }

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
                vm.getReceivedInvites(token)
                vm.getSentInvites(token)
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

    Scaffold (
        modifier = Modifier.background(MaterialTheme.colorScheme.primary) ,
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
                            .padding(start = 32.dp)
                            .size(40.dp)
                            .clickable(onClick = { navController.popBackStack() }),
                        painter = painterResource(R.drawable.back),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        contentDescription = "Back"
                    )
                }
            }
        }
        ){ innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.primary)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            currentUser?.let { user ->
                Text(
                    text = "Your Signature:",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = user.userSignature ?: "N/A",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
            Button(
                onClick = {
                    clipboardManager.setText(AnnotatedString(currentUser!!.userSignature.toString()))
                          },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Text("Copy to clipboard", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Button(
                onClick = {
                    scope.launch {
                        val token = tokenStorage.getToken()
                        token?.let {
                            vm.reloadSignature(it)
                            vm.getReceivedInvites(it)
                            vm.getSentInvites(it)
                        }
                    }
                          },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Text("Refresh Signature", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }



            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Send Invite",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                OutlinedTextField(
                    value = inviteSignature,
                    onValueChange = { inviteSignature = it },
                    label = { Text("User Signature") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onPrimary,
                        focusedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
                Button(
                    onClick = {
                        scope.launch {
                            val token = tokenStorage.getToken()
                            if (token != null) {
                                vm.sendInvitation(token, inviteSignature)
                                inviteSignature = ""
                            } else {
                                navController.navigate("login") {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                              },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Text("Send", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            Column(
                modifier = Modifier.fillMaxWidth()
            ){
                Text(
                    modifier = Modifier.align(Alignment.Start),
                    text = "Invitations Received",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    items(invitationsReceived.take(4)) { invitation ->
                        InvitationItem(vm, invitation, currentUser!!, tokenStorage, scope, navController)
                    }
                }
                if(invitationsReceived.size > 5){
                    Button(
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer).align(Alignment.Start),
                        onClick= {
                            TODO()
                        }
                    ) {
                        Text("...")
                    }
                }
                Text(
                    modifier = Modifier.align(Alignment.Start),
                    text = "Invitations Sent",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(invitationsSent.take(4)) { invitation ->
                        InvitationItem(vm, invitation, currentUser!!, tokenStorage, scope, navController)
                    }
                }
                if(invitationsSent.size > 5){
                    Button(
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer).align(Alignment.Start),
                        onClick= {
                            TODO()
                        }
                    ) {
                        Text("...")
                    }
                }
            }
        }
    }
}

@Composable
fun InvitationItem(
    vm: MVVM,
    invitation: FriendshipDTO,
    currentUser: User,
    tokenStorage: TokenStorageAndroid,
    scope: CoroutineScope,
    navController: NavController
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        if (invitation.receiver.id == currentUser.id) { // Received
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = invitation.requester.username,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val token = tokenStorage.getToken()
                                if (token != null) {
                                    vm.acceptInvitation(token, invitation.id)
                                } else {
                                    navController.navigate("login") {
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .width(150.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Text("Accept", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                val token = tokenStorage.getToken()
                                if (token != null) {
                                    vm.declineInvitation(token, invitation.id)
                                } else {
                                    navController.navigate("login") {
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .width(150.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Text("Decline", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        } else if (invitation.requester.id == currentUser.id) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = invitation.receiver.username,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Status: ${invitation.status}",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}
