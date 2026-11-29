
package com.example.bulchat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.bulchat.locConnection.ChatManager
import kotlinx.coroutines.launch

data class MessageData(
    val id: Int,
    val message: String,
    val isSender: Boolean,
    val time: String
)


@Composable
fun chatScreen(
    name: String?,
    navController: NavController,
    chatManager: ChatManager,
    peerIp: String? = null
) {
    val messages = remember { mutableStateListOf<MessageData>() }
    var message by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Connect once to the selected peer
    LaunchedEffect(peerIp) {
        if (!peerIp.isNullOrBlank()) {
            chatManager.connectToDevice(peerIp, 8888)
        }
    }

    // RECEIVE messages -> show in UI
    LaunchedEffect(chatManager) {
        chatManager.messages.collect { text ->
            messages.add(
                MessageData(
                    id = (messages.maxOfOrNull { it.id } ?: 0) + 1,
                    message = text,
                    isSender = false,
                    time = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                        .format(java.util.Date())
                )
            )
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // Only drop the client connection, NOT the server
    DisposableEffect(Unit) {
        onDispose { chatManager.disconnectClient() }
    }

    // ... sendMessage() and the UI stay the same


    // SEND MESSAGE
    fun sendMessage() {

        val text = message.trim()

        if (text.isNotEmpty()) {

            // Add message to local UI
            messages.add(
                MessageData(
                    id = (messages.maxOfOrNull { it.id } ?: 0) + 1,
                    message = text,
                    isSender = true,
                    time = java.text.SimpleDateFormat(
                        "HH:mm",
                        java.util.Locale.getDefault()
                    ).format(java.util.Date())
                )
            )

            // Send through TCP socket
            chatManager.sendMessage(text)

            // Clear input
            message = ""

            // Scroll to latest message
            scope.launch {
                listState.animateScrollToItem(
                    messages.lastIndex
                )
            }
        }
    }

    // MAIN UI
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {

        // TOP
        TopBar(
            name = name,
            navController = navController
        )

        // MIDDLE
        MessagesList(
            messages = messages,
            listState = listState,
            modifier = Modifier.weight(1f)
        )

        // BOTTOM
        BottomBar(
            message = message,
            onMessageChange = { message = it },
            onSend = { sendMessage() }
        )
    }
}



// TOP SECTION
@Composable
fun TopBar(
    name: String?,
    navController: NavController
) {
    val colors = MaterialTheme.colorScheme

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            IconButton(
                onClick = { navController.popBackStack() }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }

            Text(
                text = name ?: "Unknown",
                modifier = Modifier.weight(1f),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )

            IconButton(onClick = { }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More",
                    tint = colors.onSurface
                )
            }
        }
    }
}


// MIDDLE SECTION
@Composable
fun MessagesList(
    messages: List<MessageData>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
            items = messages,
            key = { it.id }
        ) { msg ->
            Message(msg)
        }
    }
}


// MESSAGE BUBBLE
@Composable
fun Message(message: MessageData) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isSender)
            Arrangement.End
        else
            Arrangement.Start
    ) {

        Column(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .background(
                    color = if (message.isSender)
                        colors.primary
                    else
                        colors.surfaceVariant,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(
                    horizontal = 14.dp,
                    vertical = 9.dp
                )
        ) {

            Text(
                text = message.message,
                color = if (message.isSender)
                    colors.onPrimary
                else
                    colors.onSurface,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = message.time,
                modifier = Modifier.align(Alignment.End),
                fontSize = 10.sp,
                color = if (message.isSender)
                    colors.onPrimary.copy(alpha = 0.7f)
                else
                    colors.onSurfaceVariant
            )
        }
    }
}


// BOTTOM SECTION

@Composable
fun BottomBar(
    message: String,
    onMessageChange: (String) -> Unit,
    onSend: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        OutlinedTextField(
            value = message,
            onValueChange = onMessageChange,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            placeholder = {
                Text("Message...", fontSize = 14.sp)
            },
            shape = RoundedCornerShape(28.dp),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(
                fontSize = 14.sp
            ),
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Send
            ),
            keyboardActions = KeyboardActions(
                onSend = { onSend() }
            )
        )

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(
            onClick = onSend,
            enabled = message.isNotBlank(),
            modifier = Modifier
                .size(48.dp)
                .background(
                    colors.primary,
                    RoundedCornerShape(50)
                )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send",
                tint = colors.onPrimary
            )
        }
    }
}
