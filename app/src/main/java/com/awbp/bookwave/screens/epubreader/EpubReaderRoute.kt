@file:OptIn(org.readium.r2.shared.ExperimentalReadiumApi::class)

package com.awbp.bookwave.screens.epubreader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.awbp.bookwave.core.tts.SpeechBook
import com.awbp.bookwave.core.ui.reader.SpeechControls
import com.awbp.bookwave.core.ui.reader.spokenChunk
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.awbp.bookwave.core.designsystem.model.AppBarAction
import androidx.fragment.compose.AndroidFragment
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.awbp.bookwave.R
import com.awbp.bookwave.core.designsystem.component.BookWaveScaffoldWrapper
import kotlin.math.roundToInt
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.shared.publication.Locator

@Composable
fun EpubReaderRoute(
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    viewModel: EpubReaderViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarkState.collectAsStateWithLifecycle()
    val writeFailed by viewModel.bookmarkWriteFailed.collectAsStateWithLifecycle()
    EpubReaderScreen(
        state, darkTheme, viewModel.locator, viewModel::onLocationChanged, onBackClick,
        bookmarks, writeFailed, viewModel::addBookmark, viewModel::removeBookmark,
    )
}

@Composable
private fun EpubReaderScreen(
    state: EpubReaderUiState,
    darkTheme: Boolean,
    initialLocator: Locator?,
    onLocationChanged: (Locator) -> Unit,
    onBackClick: () -> Unit,
    bookmarks: EpubBookmarkState,
    writeFailed: Boolean,
    onAdd: () -> Unit,
    onRemove: (EpubBookmark) -> Unit,
) {
    val ready = state as? EpubReaderUiState.Ready
    var host by remember { mutableStateOf<EpubHostFragment?>(null) }
    var current by remember(ready) { mutableStateOf(initialLocator) }
    var panel by rememberSaveable { mutableStateOf<EpubPanel?>(null) }
    val spoken = spokenChunk(ready?.bookId)
    LaunchedEffect(host, spoken) { host?.followSpeech(spoken?.element) }
    val progress = current?.locations?.totalProgression
    var fontSize by rememberSaveable { mutableDoubleStateOf(1.0) }
    val preferences = remember(darkTheme, fontSize) {
        EpubPreferences(theme = if (darkTheme) Theme.DARK else Theme.LIGHT, fontSize = fontSize)
    }
    LaunchedEffect(host, preferences) { host?.applyPreferences(preferences) }

    BookWaveScaffoldWrapper(
        title = ready?.publication?.metadata?.title ?: "EPUB",
        onNavigationIconClick = onBackClick,
        isLoading = state == EpubReaderUiState.Loading,
        actions = if (ready == null) emptyList() else listOf(
            AppBarAction(stringResource(R.string.epub_chapters), ImageVector.vectorResource(R.drawable.icon_list)) {
                panel = EpubPanel.Chapters
            },
            AppBarAction(stringResource(R.string.epub_bookmarks), ImageVector.vectorResource(R.drawable.icon_bookmark)) {
                panel = EpubPanel.Bookmarks
            },
        ),
        bottomBar = {
            if (ready != null) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { host?.turnPage(false) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.epub_previous))
                    }
                    TextButton(onClick = { fontSize -= 0.125 }, enabled = fontSize > 0.625) { Text("A−") }
                    SpeechControls(bookId = ready.bookId, compact = true) {
                        SpeechBook.Epub(
                            ready.bookId, ready.publication.metadata.title ?: "EPUB",
                            host?.visiblePosition() ?: current,
                        )
                    }
                    Text(progress?.let { "${(it * 100).roundToInt()}%" } ?: "—")
                    TextButton(onClick = { fontSize += 0.125 }, enabled = fontSize < 2.5) { Text("A+") }
                    IconButton(onClick = { host?.turnPage(true) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.epub_next))
                    }
                }
            }
        },
    ) {
        if (ready != null) {
            AndroidFragment<EpubHostFragment>(modifier = Modifier.fillMaxSize()) { fragment ->
                host = fragment
                fragment.bind(ready.publication, initialLocator, preferences) { location ->
                    current = location
                    onLocationChanged(location)
                }
            }
            panel?.let {
                EpubNavigationSheet(
                    panel = it,
                    publication = ready.publication,
                    current = current,
                    bookmarks = bookmarks,
                    writeFailed = writeFailed,
                    onAdd = onAdd,
                    onRemove = onRemove,
                    onChapter = { link -> host?.navigateTo(link) == true },
                    onBookmark = { locator -> host?.navigateTo(locator) == true },
                    onDismiss = { panel = null },
                )
            }
        } else if (state == EpubReaderUiState.Unavailable) {
            Text(stringResource(R.string.epub_unavailable))
        }
    }
}
