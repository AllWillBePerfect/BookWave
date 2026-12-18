@file:OptIn(org.readium.r2.shared.ExperimentalReadiumApi::class)

package com.awbp.bookwave.screens.epubreader

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.lifecycleScope
import com.awbp.bookwave.R
import kotlinx.coroutines.launch
import org.readium.r2.navigator.Decoration
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication

class EpubHostFragment : Fragment() {
    private var speechId = 0L
    private var navigator: EpubNavigatorFragment? = null
    private var attachNavigator: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // Restored children are placeholders until the publication is reopened.
        childFragmentManager.fragmentFactory = EpubNavigatorFragment.createDummyFactory()
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?) =
        FragmentContainerView(requireContext()).apply { id = R.id.epub_navigator }

    override fun onStart() {
        super.onStart()
        attachNavigator?.invoke()
    }

    fun bind(
        publication: Publication,
        initialLocator: Locator?,
        preferences: EpubPreferences,
        onLocationChanged: (Locator) -> Unit,
    ) {
        attachNavigator = {
            if (navigator == null && view != null && !childFragmentManager.isStateSaved) {
                val factory = EpubNavigatorFactory(publication).createFragmentFactory(
                    initialLocator = initialLocator,
                    initialPreferences = preferences,
                )
                val reader = factory.instantiate(
                    requireContext().classLoader, EpubNavigatorFragment::class.java.name,
                ) as EpubNavigatorFragment
                navigator = reader
                childFragmentManager.beginTransaction()
                    .replace(R.id.epub_navigator, reader)
                    .commitNow()
                viewLifecycleOwner.lifecycleScope.launch {
                    reader.currentLocator.collect(onLocationChanged)
                }
            }
        }
        attachNavigator?.invoke()
    }

    suspend fun followSpeech(locator: Locator?) {
        val reader = navigator ?: return
        val highlights = if (locator == null) emptyList() else {
            reader.go(locator, false)
            listOf(Decoration(
                id = "spoken-${++speechId}",
                locator = locator,
                style = Decoration.Style.Highlight(tint = 0xFFFFB300.toInt(), isActive = true),
            ))
        }
        reader.applyDecorations(highlights, "bookwave-speech")
    }

    fun applyPreferences(preferences: EpubPreferences) {
        navigator?.submitPreferences(preferences)
    }

    suspend fun visiblePosition(): Locator? = navigator?.firstVisibleElementLocator()

    fun navigateTo(link: Link) = navigator?.go(link, true) == true

    fun navigateTo(locator: Locator) = navigator?.go(locator, true) == true

    fun turnPage(forward: Boolean) {
        if (forward) navigator?.goForward(true) else navigator?.goBackward(true)
    }

    override fun onDestroyView() {
        navigator = null
        super.onDestroyView()
    }
}
