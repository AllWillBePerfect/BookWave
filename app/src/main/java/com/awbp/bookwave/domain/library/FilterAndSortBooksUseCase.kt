package com.awbp.bookwave.domain.library

import com.awbp.bookwave.core.model.Book
import com.awbp.bookwave.core.model.BookSortOrder
import com.awbp.bookwave.core.model.ShelfFilters
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

class FilterAndSortBooksUseCase @Inject constructor() {
    operator fun invoke(
        books: List<Book>,
        query: String = "",
        filters: ShelfFilters = ShelfFilters(),
        sortOrder: BookSortOrder = BookSortOrder.NEWEST_FIRST,
    ): List<Book> {
        val terms = query.searchKey().split(whitespace).filter(String::isNotEmpty)
        return books.filter { book ->
            (filters.fileType == null || book.fileType == filters.fileType) &&
                (filters.readingStatus == null || book.readingStatus == filters.readingStatus) &&
                (!filters.favoritesOnly || book.isFavorite) &&
                (terms.isEmpty() || book.matches(terms))
        }.sortedWith(sortOrder.comparator().thenBy { it.id })
    }

    private fun Book.matches(terms: List<String>): Boolean {
        val titleKey = title.searchKey()
        val authorKey = author.orEmpty().searchKey()
        return terms.all { it in titleKey || it in authorKey }
    }

    private fun String.searchKey() = lowercase().replace('ё', 'е')

    private fun BookSortOrder.comparator(): Comparator<Book> = when (this) {
        BookSortOrder.NEWEST_FIRST -> compareByDescending { it.addedAt }
        BookSortOrder.OLDEST_FIRST -> compareBy { it.addedAt }
        BookSortOrder.TITLE_ASC, BookSortOrder.TITLE_DESC -> {
            val collator = Collator.getInstance(Locale.forLanguageTag("ru")).apply {
                strength = Collator.SECONDARY
            }
            val byTitle = compareBy<Book, String>(collator) { it.title }
            if (this == BookSortOrder.TITLE_ASC) byTitle else byTitle.reversed()
        }
        BookSortOrder.RECENTLY_OPENED -> compareBy(nullsLast(reverseOrder<Long>())) { it.lastOpenedAt }
        BookSortOrder.LEAST_RECENTLY_OPENED -> compareBy(nullsLast(naturalOrder<Long>())) { it.lastOpenedAt }
    }

    private val whitespace = Regex("[\\s\\p{Z}]+")
}
