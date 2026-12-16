package com.awbp.bookwave

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.awbp.bookwave.screens.details.BookDetailsRoute
import com.awbp.bookwave.screens.home.HomeRoute
import com.awbp.bookwave.screens.pdfreader.PdfReaderRoute
import com.awbp.bookwave.screens.reader.ReaderRoute
import com.awbp.bookwave.screens.settings.SettingsRoute
import com.awbp.bookwave.screens.shelf.ShelfContentRoute
import com.awbp.bookwave.screens.shelf.ShelfScreenRoute
import kotlinx.serialization.Serializable

sealed interface Route {
    @Serializable
    data object Home : Route

    @Serializable
    data object Shelf : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data class BookDetails(val bookId: String) : Route

    @Serializable
    data class Reader(val bookId: String, val experimental: Boolean = false) : Route
}

@Composable
internal fun BookWaveNavHost(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val openBook: (String) -> Unit = { bookId ->
        navController.navigate(Route.Reader(bookId)) { launchSingleTop = true }
    }
    val openDetails: (String) -> Unit = { bookId ->
        navController.navigate(Route.BookDetails(bookId)) { launchSingleTop = true }
    }
    NavHost(
        navController = navController,
        startDestination = Route.Home,
        modifier = modifier,
    ) {
        composable<Route.Home> {
            HomeRoute(
                booksContent = {
                    ShelfContentRoute(
                        onBookClick = openDetails,
                        onContinueReading = openBook,
                    )
                },
                onSettingsClick = {
                    navController.navigate(Route.Settings) { launchSingleTop = true }
                },
            )
        }
        composable<Route.Shelf> {
            ShelfScreenRoute(
                onBookClick = openDetails,
                onContinueReading = openBook,
                onBackClick = { navController.popBackStack() },
            )
        }
        composable<Route.BookDetails> {
            BookDetailsRoute(
                onBackClick = { navController.popBackStack() },
                onRead = openBook,
                onTryReader = { id ->
                    navController.navigate(Route.Reader(id, experimental = true)) { launchSingleTop = true }
                },
            )
        }
        composable<Route.Reader> { entry ->
            if (entry.toRoute<Route.Reader>().experimental) {
                PdfReaderRoute(onBackClick = { navController.popBackStack() })
            } else {
                ReaderRoute(darkTheme = darkTheme, onBackClick = { navController.popBackStack() })
            }
        }
        composable<Route.Settings> {
            SettingsRoute(
                onBackClick = { navController.popBackStack() },
            )
        }
    }
}