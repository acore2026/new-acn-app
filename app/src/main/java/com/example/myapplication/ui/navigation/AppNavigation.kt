package com.example.myapplication.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.myapplication.ui.screen.ChatScreen
import com.example.myapplication.ui.screen.RobotInfoScreen
import com.example.myapplication.ui.screen.ScanScreen
import com.example.myapplication.viewmodel.RobotViewModel

object Routes {
    const val SCAN = "scan"
    const val ROBOT_INFO = "robot_info"
    const val CHAT = "chat"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val viewModel: RobotViewModel = viewModel()
    val context = LocalContext.current

    val demoQrJson = """
        {
            "publicKey": "rsa-2048-xxxxx",
            "name": "RobotDog",
            "url": "http://141.51.11.215:9092/",
            "ability": {
                "robotForm": "RobotDog",
                "robotAbility": ["Camera", "Payload: 10KG", "Battery: 10km"]
            },
            "permission": {
                "DiscoveredorNot": true,
                "InvitationAllowed": false,
                "PickupAllowed": true
            }
        }
    """.trimIndent()

    NavHost(
        navController = navController,
        startDestination = Routes.SCAN,
        modifier = Modifier.fillMaxSize().background(Color.White)
    ) {
        composable(Routes.SCAN) {
            ScanScreen(
                onQrScanned = { json ->
                    viewModel.disableDemoMode()
                    if (viewModel.parseQrCode(json)) {
                        navController.navigate(Routes.ROBOT_INFO)
                    } else {
                        Toast.makeText(context, "Invalid QR code format", Toast.LENGTH_SHORT).show()
                    }
                },
                onDemoMode = {
                    viewModel.enableDemoMode()
                    viewModel.parseQrCode(demoQrJson)
                    navController.navigate(Routes.ROBOT_INFO)
                }
            )
        }

        composable(Routes.ROBOT_INFO) {
            RobotInfoScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onApplySuccess = {
                    navController.navigate(Routes.CHAT) {
                        popUpTo(Routes.SCAN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.CHAT) {
            ChatScreen(
                viewModel = viewModel,
                onBack = {
                    navController.navigate(Routes.SCAN) {
                        popUpTo(Routes.CHAT) { inclusive = true }
                    }
                }
            )
        }
    }
}
