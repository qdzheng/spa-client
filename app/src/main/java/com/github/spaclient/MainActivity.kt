package com.github.spaclient

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.github.spaclient.ui.ProfileEditScreen
import com.github.spaclient.ui.ProfileListScreen
import com.github.spaclient.ui.QrScanScreen
import com.github.spaclient.ui.theme.DeepSpaceBlack
import com.github.spaclient.ui.theme.FwknopClientTheme
import com.github.spaclient.ui.viewmodel.ProfileViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: ProfileViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FwknopClientTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DeepSpaceBlack
                ) {
                    val navController = rememberNavController()
                    NavHost(
                        navController = navController,
                        startDestination = "profiles"
                    ) {
                        composable("profiles") {
                            ProfileListScreen(
                                viewModel = viewModel,
                                onAddProfile = {
                                    navController.navigate("edit_profile")
                                },
                                onEditProfile = { profileId ->
                                    navController.navigate("edit_profile?profileId=$profileId")
                                },
                                onScanQr = {
                                    navController.navigate("scan_qr")
                                }
                            )
                        }

                        composable(
                            route = "edit_profile?profileId={profileId}",
                            arguments = listOf(
                                navArgument("profileId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { backStackEntry ->
                            val profileId = backStackEntry.arguments?.getString("profileId")
                            ProfileEditScreen(
                                viewModel = viewModel,
                                profileId = profileId,
                                onNavigateBack = {
                                    navController.popBackStack()
                                    viewModel.loadProfiles()
                                }
                            )
                        }

                        composable("scan_qr") {
                            QrScanScreen(
                                viewModel = viewModel,
                                onNavigateBack = {
                                    navController.popBackStack()
                                    viewModel.loadProfiles()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
