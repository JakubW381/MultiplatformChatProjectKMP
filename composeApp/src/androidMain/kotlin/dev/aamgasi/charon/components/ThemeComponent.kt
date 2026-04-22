package dev.aamgasi.charon.components

import MyThemeColor
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import dev.aamgasi.charon.MVVM
import dev.aamgasi.charon.R
import dev.aamgasi.charon.auth.TokenStorageAndroid
import getSelectedThemeColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeComponent(
    vm: MVVM,
    context: Context,
    navController: NavController,
    onDismissRequest: () -> Unit
) {
    val currentUser by vm.currentUser.collectAsState()
    var selectedTheme by remember(currentUser) {
        mutableStateOf(currentUser?.theme ?: MyThemeColor.MAIN)
    }
    val scope = rememberCoroutineScope()

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp)
            ) {
                Text(
                    text = "Select Theme",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(50.dp),
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(MyThemeColor.entries) { entry ->
                        val themeColors = getSelectedThemeColors(entry)
                        Icon(
                            modifier = Modifier.size(100.dp)
                                .background(themeColors.second.primary, CircleShape)
                                .aspectRatio(1f)
                                .border(color = themeColors.second.primary, shape =  CircleShape, width =  if(selectedTheme == entry) 4.dp else 0.dp)
                                .clickable(
                                    onClick = {
                                        selectedTheme = entry
                                    }
                                ),
                            painter  = painterResource(R.drawable.charonlogoblack),
                            tint = themeColors.first.primary,
                            contentDescription = "Selected"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = onDismissRequest
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val tokenStorage = TokenStorageAndroid(context)
                            scope.launch {
                                val token = tokenStorage.getToken()
                                if (token.isNullOrEmpty()) {
                                    navController.navigate("login")
                                } else {
                                    vm.themeUpdate(token = token, theme = selectedTheme)
                                    navController.popBackStack()
                                }
                            }
                        }
                    ) {
                        Text("Accept")
                    }
                }
            }
        }
    }
}
