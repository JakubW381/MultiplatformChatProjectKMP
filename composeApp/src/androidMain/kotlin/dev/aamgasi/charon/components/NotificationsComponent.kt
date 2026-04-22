package dev.aamgasi.charon.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import charon.model.dto.SignatureAnswerDto
import charon.model.notifications.Notification
import charon.model.notifications.NotificationType
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.TokenStorageAndroid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun NotificationsComponent(
    vm: MVVM,
    tokenStorageAndroid: TokenStorageAndroid,
    onDismissRequest: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val notifications by vm.notifications.collectAsState()
    val scope = rememberCoroutineScope()

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 400.dp)
        ) {
            Row {
                Text("Notifications")
                IconButton(
                    enabled = notifications.isNotEmpty(),
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            val token = tokenStorageAndroid.getToken()
                            if (token != null) {
                                vm.deleteAllNotifications(token)
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "DeleteAll",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            if (notifications.isNotEmpty()){
                LazyColumn {
                    items(notifications) { notification ->
                        NotificationRecord(
                            notification,
                            vm,
                            clipboardManager,
                            tokenStorageAndroid
                        )
                    }
                }
            }else{
                Column (
                    modifier = Modifier.fillMaxSize().background(color = MaterialTheme.colorScheme.primary),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ){
                    Icon(
                        modifier = Modifier.size(30.dp),
                        painter = painterResource(R.drawable.charonlogoblack),
                        tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                        contentDescription = "Charon"
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Nothing to see here...",fontSize = 6.sp,color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                }
            }

        }
    }
}

@Composable
fun NotificationRecord(
    notification: Notification,
    vm: MVVM, clipboardManager: androidx.compose.ui.platform.ClipboardManager, tokenStorageAndroid: TokenStorageAndroid
) {

    val scope = rememberCoroutineScope()

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (notification.read) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = "unRead",
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
        when (notification.notificationType) {
            NotificationType.FRIEND_REMOVAL -> {
                Text(notification.sender?.username + " removed you from their friend list.")
            }

            NotificationType.FRIEND_INVITE_ACCEPT -> {
                Text(notification.sender?.username + " accepted your friend request.")
            }

            NotificationType.FRINED_INVITE_REJECT -> {
                Text(notification.sender?.username + " declined your friend request.")
            }

            NotificationType.JOINED_GROUPCHAT -> {
                Text(notification.sender?.username + " added you to the " + notification.content)
            }

            NotificationType.LEFT_FROM_GROUPCHAT -> {
                Text(notification.sender?.username + " removed you from " + notification.content)
            }

            NotificationType.SIGNATURE_ASK -> {
                Column {
                    Text(notification.sender?.username + " removed you from their friend list")
                    Row(Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    val token = tokenStorageAndroid.getToken()
                                    if (token != null) {
                                        vm.signatureAnswer(
                                            token,
                                            SignatureAnswerDto(
                                                notification.id,
                                                true
                                            )
                                        )
                                    }
                                }
                            }
                        ) {
                            Text("Accept")
                        }
                        Button(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    val token = tokenStorageAndroid.getToken()
                                    if (token != null) {
                                        vm.signatureAnswer(
                                            token,
                                            SignatureAnswerDto(
                                                notification.id,
                                                false
                                            )
                                        )
                                    }
                                }
                            }
                        ) {
                            Text("Decline")
                        }
                    }
                }
            }

            NotificationType.SIGNATURE_ACCEPT -> {
                Column {
                    Text(notification.sender?.username + ": Hi!\n here is my signature, feel free to add me.")
                    Row {
                        notification.content?.let { Text(it) }
                        IconButton(
                            onClick = {
                                notification.content?.let { AnnotatedString(it) }?.let { clipboardManager.setText(it) }
                            }
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                "Copy To Clipboard",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            NotificationType.SIGNATURE_REJECT -> {
                Text(notification.sender?.username + " removed you from " + notification.content)
            }

            NotificationType.SYSTEM_NOTIFICATION -> {
                notification.content?.let { Text(it) }
            }
        }
        IconButton(
            onClick = {
                scope.launch(Dispatchers.IO) {
                    val token = tokenStorageAndroid.getToken()
                    if (token != null) {
                        vm.deleteNotification(
                            token,
                            notification.id
                        )
                    }
                }
            }
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Delete Notification",
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}