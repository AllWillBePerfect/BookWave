package com.awbp.bookwave

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.FileType
import com.awbp.bookwave.screens.epubreader.EpubReaderRoute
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
    data class EpubReader(val bookId: String) : Route

    @Serializable
    data class Reader(val bookId: String, val experimental: Boolean = false) : Route
}

@Composable
internal fun BookWaveNavHost(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val openBook: (Book) -> Unit = { book ->
        when (book.fileType) {
            FileType.PDF -> navController.navigate(Route.Reader(book.id)) { launchSingleTop = true }
            FileType.EPUB -> navController.navigate(Route.EpubReader(book.id)) { launchSingleTop = true }
        }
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
                onOpenBook = openBook,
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
        composable<Route.EpubReader> {
            EpubReaderRoute(darkTheme = darkTheme, onBackClick = { navController.popBackStack() })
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