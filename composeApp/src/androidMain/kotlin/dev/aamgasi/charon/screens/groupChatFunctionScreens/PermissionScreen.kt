import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import charon.model.conversation.permission.PermissionType
import charon.model.dto.PermissionDto
import coil.compose.AsyncImage
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.TokenStorageAndroid
import dev.aamgasi.charon.model.UserInfo
import dev.aamgasi.charon.model.conversation.Conversation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionScreen(
    conversationId: String,
    vm: MVVM,
    navController: NavController,
    tokenStorage: TokenStorageAndroid
) {

    val currentUserInfo by vm.currentUser.collectAsState()
    val conversations by vm.groupChats.collectAsState()

    var currentConversation = conversations.first { it.id == conversationId }
    val isAdmin = currentUserInfo?.id == currentConversation.adminId



    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            modifier = Modifier
                                .padding(start = 32.dp)
                                .size(40.dp)
                                .clickable(onClick = { navController.popBackStack() }),
                            painter = painterResource(R.drawable.back),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            contentDescription = "Back"
                        )
                        Text("Permissions")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(Modifier
            .fillMaxSize()
            .padding(innerPadding)) {


                Text("Admin:")
                val adminInfo = currentConversation.participants.first { it.id == currentConversation.adminId }
                Row(
                    Modifier
                        .fillMaxWidth()

                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        AsyncImage(
                            model = adminInfo.avatar
                                    ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                            contentDescription = "Profile",
                            modifier = Modifier
                                .size(35.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(adminInfo.username)
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            modifier = Modifier
                                .size(20.dp),
                            imageVector = Icons.Default.Check,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            contentDescription = "Admin"
                        )
                    }
                }
                Text("Participants: ")
                LazyColumn(Modifier.fillMaxWidth()) {
                    items(currentConversation.participants.filterNot { it.id == currentConversation.adminId }.toList()) { participant ->
                        SlimUserPermissionsRecord(participant, isAdmin, vm, currentConversation, tokenStorage)
                    }
                }

        }
    }
}

@Composable
fun SlimUserPermissionsRecord(
    userInfo: UserInfo,
    isPermitted: Boolean,
    vm: MVVM,
    currentConversation: Conversation,
    tokenStorage: TokenStorageAndroid
) {

    val scope = rememberCoroutineScope()

    val hasInvitePermission = currentConversation.permissionList
        ?.any { it.permissionType == PermissionType.INVITE && it.userId == userInfo.id } == true

    val hasRemovalPermission = currentConversation.permissionList
        ?.any { it.permissionType == PermissionType.KICK && it.userId == userInfo.id } == true

    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Start) {
            AsyncImage(
                model = userInfo.avatar
                    ?: "https://res.cloudinary.com/dkpdlrwvw/image/upload/v1753169832/noAvatar_kryvrc.png",
                contentDescription = "Profile",
                modifier = Modifier
                    .size(35.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(8.dp))
            Text(userInfo.username)
        }

        IconButton(
            enabled = isPermitted,
            onClick = {
                if (hasInvitePermission) {
                    scope.launch(Dispatchers.IO) {
                        val token = tokenStorage.getToken()
                        if (token != null) {
                            vm.removePermissions(
                                token,
                                PermissionDto(userInfo.id, currentConversation.id, PermissionType.INVITE)
                            )
                        }
                    }
                } else {
                    scope.launch(Dispatchers.IO) {
                        val token = tokenStorage.getToken()
                        if (token != null) {
                            vm.grantPermissions(
                                token,
                                PermissionDto(userInfo.id, currentConversation.id, PermissionType.INVITE)
                            )
                        }
                    }
                }
            }
        ) {
            Icon(
                modifier = Modifier
                    .size(20.dp),
                imageVector = Icons.Default.Close,
                tint = if (hasInvitePermission) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimary.copy(
                    alpha = 0.5f
                ),
                contentDescription = "Invite Permission"
            )
        }
        IconButton(
            enabled = isPermitted,
            onClick = {
                if (hasRemovalPermission) {
                    scope.launch(Dispatchers.IO) {
                        val token = tokenStorage.getToken()
                        if (token != null) {
                            vm.removePermissions(
                                token,
                                PermissionDto(userInfo.id, currentConversation.id, PermissionType.KICK)
                            )
                        }
                    }
                } else {
                    scope.launch(Dispatchers.IO) {
                        val token = tokenStorage.getToken()
                        if (token != null) {
                            vm.grantPermissions(
                                token,
                                PermissionDto(userInfo.id, currentConversation.id, PermissionType.KICK)
                            )
                        }
                    }
                }
            }
        ) {
            Icon(
                modifier = Modifier
                    .size(20.dp),
                imageVector = Icons.Default.Close,
                tint = if (hasRemovalPermission) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimary.copy(
                    alpha = 0.5f
                ),
                contentDescription = "Removal Permission"
            )
        }

    }
}
