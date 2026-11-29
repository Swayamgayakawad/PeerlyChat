package com.example.bulchat

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.bulchat.locConnection.ChatManager
import com.example.bulchat.locConnection.DiscoveryEngine
import com.example.bulchat.locConnection.NearbyUser
import com.example.bulchat.ui.theme.BulChatTheme
import com.example.bulchat.ui.theme.NearbyUsersScreen
import com.example.bulchat.ui.theme.login
import com.example.bulchat.viwemodel.LoginViewModel
import com.example.bulchat.viwemodel.loginStatus

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BulChatTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(
    viewModel: LoginViewModel = viewModel()
) {
    val context = LocalContext.current

    // ONE ChatManager for the whole app, always listening as a server
    val chatManager = remember { ChatManager() }

    DisposableEffect(chatManager) {
        chatManager.startServer()
        onDispose { chatManager.stopServer() }
    }

    // Load username
    LaunchedEffect(Unit) {
        viewModel.loadUserName()
        viewModel.chakLoginStatus()
    }

    val name = viewModel.userName

    val discoveryEngine = remember(context, name) {
        DiscoveryEngine(
            context = context.applicationContext,
            userName = name
        )
    }

    val nearbyUsers by discoveryEngine.nearbyUsers.collectAsState()

    DisposableEffect(discoveryEngine, loginStatus.isLoggedIn, name) {
        if (loginStatus.isLoggedIn && name.isNotBlank()) {
            discoveryEngine.start()
        }
        onDispose { discoveryEngine.stop() }
    }

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {

        // LOGIN
        composable("login") {
            LaunchedEffect(loginStatus.isLoggedIn) {
                if (loginStatus.isLoggedIn) {
                    navController.navigate("chat") {
                        popUpTo("login") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            if (!loginStatus.isLoggedIn) {
                login(navController)
            }
        }

        // NEARBY USERS LIST
        composable("chat") {
            NearbyUsersScreen(
                users = nearbyUsers,
                navController = navController
            )
        }

        // INDIVIDUAL CHAT
        composable(
            route = "chat_screen/{name}/{ip}",
            enterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(350)
                )
            },
            exitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(350)
                )
            },
            popEnterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(350)
                )
            },
            popExitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(350)
                )
            }
        ) { backStackEntry ->
            val chatName = backStackEntry.arguments?.getString("name") ?: ""
            val ip = backStackEntry.arguments?.getString("ip")

            chatScreen(
                name = chatName,
                navController = navController,
                chatManager = chatManager,
                peerIp = ip
            )
        }
    }
}
