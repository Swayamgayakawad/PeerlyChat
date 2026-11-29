
package com.example.bulchat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.bulchat.locConnection.DiscoveryEngine
import com.example.bulchat.ui.theme.BulChatTheme
import com.example.bulchat.ui.theme.chat
import com.example.bulchat.ui.theme.login
import com.example.bulchat.viwemodel.LoginViewModel
import com.example.bulchat.viwemodel.loginStatus
import com.example.bulchat.locConnection.ChatManager
import androidx.compose.runtime.remember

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
    val chatManager = remember {
        ChatManager()
    }
    DisposableEffect(chatManager) {
        chatManager.startServer()

        onDispose {
            chatManager.stopServer()
        }
    }
    val context = LocalContext.current

    // Load username from Room
    LaunchedEffect(Unit) {
        viewModel.loadUserName()
        viewModel.chakLoginStatus()
    }

    val name = viewModel.userName

    // Create Discovery Engine only when username changes
    val discoveryEngine = remember(context, name) {
        DiscoveryEngine(
            context = context.applicationContext,
            userName = name
        )
    }

    // Observe nearby devices
    val nearbyUsers by discoveryEngine.nearbyUsers.collectAsState()

    // Start and stop discovery
    DisposableEffect(discoveryEngine, loginStatus.isLoggedIn, name) {

        if (loginStatus.isLoggedIn && name.isNotBlank()) {
            discoveryEngine.start()
        }

        onDispose {
            discoveryEngine.stop()
        }
    }

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {

        // LOGIN SCREEN
        composable("login") {

            LaunchedEffect(loginStatus.isLoggedIn) {

                if (loginStatus.isLoggedIn) {
                    navController.navigate("chat") {
                        popUpTo("login") {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            }

            if (!loginStatus.isLoggedIn) {
                login(navController)
            }
        }

        // CHAT LIST SCREEN
        composable("chat") {
            chat(
                navController = navController,
                users = nearbyUsers
            )
        }

        // INDIVIDUAL CHAT SCREEN
        composable(
            route = "chat_screen/{name}",

            // Opening animation
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(350)
                )
            },

            // Closing animation when navigating forward
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(350)
                )
            },

            // Previous screen enters when pressing Back
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(350)
                )
            },

            // Chat screen closes when pressing Back
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(350)
                )
            }

        ) { backStackEntry ->

            val chatName =
                backStackEntry.arguments?.getString("name") ?: ""

            chatScreen(chatName, navController)
        }
    }
}
