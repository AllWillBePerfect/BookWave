package com.awbp.bookwave

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.awbp.bookwave.screens.sample.SampleRoute
import com.awbp.bookwave.ui.theme.BookWaveBackground
import com.awbp.bookwave.ui.theme.BookWaveTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.serialization.Serializable

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppWrapper()
        }
    }
}

@Composable
private fun AppWrapper() {
    BookWaveTheme() {
        BookWaveBackground {
            App()
        }
    }
}

sealed interface Route {
    @Serializable
    data object Home : Route
}

@Composable
fun App(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = Route.Home,
        modifier = modifier,
    ) {
        composable<Route.Home> {
            SampleRoute()
        }
    }
}