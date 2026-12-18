package com.awbp.bookwave.core.ui.book

internal enum class CoverMotif {
    NIGHT, CARDS, BLOSSOM, HEART, SEA, SPACE, DESERT, MOUNTAINS, COMPASS, SUN;

    companion object {
        private val keywords = listOf(
            CARDS to listOf("пиковая", "картеж", "шахмат", "queen of spades", "poker"),
            BLOSSOM to listOf("вишнев", "сад", "цветок", "цветы", "весна", "garden", "cherry", "flower"),
            HEART to listOf("любов", "сердц", "влюбл", "романтик", "love", "heart"),
            SPACE to listOf("космос", "планет", "солярис", "марсиан", "галактик", "звезд", "space", "planet"),
            NIGHT to listOf("ноч", "лун", "сумерк", "night", "moon"),
            SEA to listOf("море", "моря", "океан", "корабл", "остров", "капитан", "ocean", "island", "sea"),
            DESERT to listOf("дюн", "пустын", "песк", "dune", "desert"),
            MOUNTAINS to listOf("горы", "горах", "вершин", "альп", "mountain"),
            COMPASS to listOf("путешеств", "приключен", "вокруг света", "journey", "adventure"),
            SUN to listOf("солнц", "рассвет", "закат", "sunrise", "sunset"),
        )
        private val separators = Regex("[^\\p{L}\\p{N}]+")
        private val neutral = listOf(MOUNTAINS, COMPASS, SUN, NIGHT, SEA, BLOSSOM)

        fun forTitle(title: String): CoverMotif {
            val key = title.trim().lowercase().replace('ё', 'е')
            val tokens = key.split(separators)
            return keywords.firstOrNull { (_, words) ->
                words.any { word ->
                    if (' ' in word) word in key else tokens.any { it.startsWith(word) }
                }
            }?.first
                ?: neutral[(key.hashCode() and Int.MAX_VALUE) % neutral.size]
        }
    }
}
