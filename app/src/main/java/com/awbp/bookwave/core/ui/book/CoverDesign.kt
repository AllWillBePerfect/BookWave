package com.awbp.bookwave.core.ui.book

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.awbp.bookwave.R
import com.awbp.bookwave.core.model.CoverMotif
import com.awbp.bookwave.domain.cover.ResolveBookCoverUseCase

internal enum class CoverPalette(val paper: Color, val ink: Color, val line: Color) {
    NIGHT(Color(0xFF25254C), Color(0xFFE0D6FF), Color(0xFF8784BE)),
    CARDS(Color(0xFF502837), Color(0xFFFFD1D1), Color(0xFFC17F94)),
    BLOSSOM(Color(0xFF203F35), Color(0xFFF0EEC7), Color(0xFFA6BD89)),
    HEART(Color(0xFF543327), Color(0xFFFFD9A9), Color(0xFFCE976A)),
    SEA(Color(0xFF103C4B), Color(0xFFC8F5EC), Color(0xFF73B7BD)),
    SPACE(Color(0xFF382451), Color(0xFFF6D6FF), Color(0xFFA489C8)),
    DESERT(Color(0xFF63391F), Color(0xFFFFE0AB), Color(0xFFD59051)),
    MOUNTAINS(Color(0xFF233850), Color(0xFFD4EEFF), Color(0xFF829FBE)),
    COMPASS(Color(0xFF364334), Color(0xFFF9E9B9), Color(0xFFBCAA76)),
    SUN(Color(0xFF622E32), Color(0xFFFFDEB8), Color(0xFFD68966)),
    JADE(Color(0xFF123C38), Color(0xFFB4F4CD), Color(0xFF79B69E)),
    PLUM(Color(0xFF4A2546), Color(0xFFFFD1F1), Color(0xFFD58CBA)),
    SLATE(Color(0xFF2D3442), Color(0xFFE2ECFF), Color(0xFF95AEC8)),
    WINE(Color(0xFF532033), Color(0xFFFFDFB9), Color(0xFFDD9691)),
    INDIGO(Color(0xFF252F68), Color(0xFFFFECB0), Color(0xFF8DA0D7)),
}

internal data class CoverDesign(val motif: CoverMotif, val palette: CoverPalette)

@Composable
internal fun rememberCoverDesign(title: String, author: String?): CoverDesign = remember(title, author) {
    val motif = ResolveBookCoverUseCase(title, author)
    val palette = when (motif) {
        CoverMotif.NIGHT -> CoverPalette.NIGHT
        CoverMotif.CARDS -> CoverPalette.CARDS
        CoverMotif.BLOSSOM -> CoverPalette.BLOSSOM
        CoverMotif.HEART -> CoverPalette.HEART
        CoverMotif.SEA -> CoverPalette.SEA
        CoverMotif.SPACE -> CoverPalette.SPACE
        CoverMotif.DESERT -> CoverPalette.DESERT
        CoverMotif.MOUNTAINS -> CoverPalette.MOUNTAINS
        CoverMotif.COMPASS -> CoverPalette.COMPASS
        CoverMotif.SUN -> CoverPalette.SUN
        else -> {
            val seed = (title.trim().lowercase() + "|" + author.orEmpty().trim().lowercase()).hashCode()
            CoverPalette.entries[(seed and Int.MAX_VALUE) % CoverPalette.entries.size]
        }
    }
    CoverDesign(motif, palette)
}

@get:DrawableRes
internal val CoverMotif.drawable: Int?
    get() = when (this) {
        CoverMotif.PINE -> R.drawable.cover_pine
        CoverMotif.LEAF -> R.drawable.cover_leaf
        CoverMotif.BUTTERFLY -> R.drawable.cover_butterfly
        CoverMotif.SNOW -> R.drawable.cover_snow
        CoverMotif.RAIN -> R.drawable.cover_rain
        CoverMotif.BIRD -> R.drawable.cover_bird
        CoverMotif.WHALE -> R.drawable.cover_whale
        CoverMotif.FOX -> R.drawable.cover_fox
        CoverMotif.MUSHROOM -> R.drawable.cover_mushroom
        CoverMotif.WAVE -> R.drawable.cover_wave
        CoverMotif.LETTER -> R.drawable.cover_letter
        CoverMotif.RINGS -> R.drawable.cover_rings
        CoverMotif.ROSE -> R.drawable.cover_rose
        CoverMotif.LOCK -> R.drawable.cover_lock
        CoverMotif.CUP -> R.drawable.cover_cup
        CoverMotif.HOME -> R.drawable.cover_home
        CoverMotif.MUSIC -> R.drawable.cover_music
        CoverMotif.BROKEN -> R.drawable.cover_broken
        CoverMotif.GIFT -> R.drawable.cover_gift
        CoverMotif.CANDLE -> R.drawable.cover_candle
        CoverMotif.ROCKET -> R.drawable.cover_rocket
        CoverMotif.UFO -> R.drawable.cover_ufo
        CoverMotif.ROBOT -> R.drawable.cover_robot
        CoverMotif.COMET -> R.drawable.cover_comet
        CoverMotif.GALAXY -> R.drawable.cover_galaxy
        CoverMotif.PORTAL -> R.drawable.cover_portal
        CoverMotif.CHIP -> R.drawable.cover_chip
        CoverMotif.SATELLITE -> R.drawable.cover_satellite
        CoverMotif.STAR -> R.drawable.cover_star
        CoverMotif.CITY -> R.drawable.cover_city
        CoverMotif.LENS -> R.drawable.cover_lens
        CoverMotif.KEY -> R.drawable.cover_key
        CoverMotif.EYE -> R.drawable.cover_eye
        CoverMotif.KNIFE -> R.drawable.cover_knife
        CoverMotif.MASK -> R.drawable.cover_mask
        CoverMotif.HAT -> R.drawable.cover_hat
        CoverMotif.PRINTS -> R.drawable.cover_prints
        CoverMotif.SKULL -> R.drawable.cover_skull
        CoverMotif.CLOCK -> R.drawable.cover_clock
        CoverMotif.DOOR -> R.drawable.cover_door
        CoverMotif.CROWN -> R.drawable.cover_crown
        CoverMotif.FORT -> R.drawable.cover_fort
        CoverMotif.SWORD -> R.drawable.cover_sword
        CoverMotif.SHIELD -> R.drawable.cover_shield
        CoverMotif.TEMPLE -> R.drawable.cover_temple
        CoverMotif.SCROLL -> R.drawable.cover_scroll
        CoverMotif.HELMET -> R.drawable.cover_helmet
        CoverMotif.HOURGLASS -> R.drawable.cover_hourglass
        CoverMotif.PYRAMID -> R.drawable.cover_pyramid
        CoverMotif.FLAG -> R.drawable.cover_flag
        CoverMotif.WAND -> R.drawable.cover_wand
        CoverMotif.DRAGON -> R.drawable.cover_dragon
        CoverMotif.POTION -> R.drawable.cover_potion
        CoverMotif.UNICORN -> R.drawable.cover_unicorn
        CoverMotif.CRYSTAL -> R.drawable.cover_crystal
        CoverMotif.TOWER -> R.drawable.cover_tower
        CoverMotif.BOW -> R.drawable.cover_bow
        CoverMotif.GHOST -> R.drawable.cover_ghost
        CoverMotif.WOLF -> R.drawable.cover_wolf
        CoverMotif.CAT -> R.drawable.cover_cat
        CoverMotif.TRAIN -> R.drawable.cover_train
        CoverMotif.PLANE -> R.drawable.cover_plane
        CoverMotif.MAP -> R.drawable.cover_map
        CoverMotif.BALLOON -> R.drawable.cover_balloon
        CoverMotif.ANCHOR -> R.drawable.cover_anchor
        CoverMotif.BEACON -> R.drawable.cover_beacon
        CoverMotif.TENT -> R.drawable.cover_tent
        CoverMotif.SUITCASE -> R.drawable.cover_suitcase
        CoverMotif.GLOBE -> R.drawable.cover_globe
        CoverMotif.BIKE -> R.drawable.cover_bike
        CoverMotif.ATOM -> R.drawable.cover_atom
        CoverMotif.DNA -> R.drawable.cover_dna
        CoverMotif.FLASK -> R.drawable.cover_flask
        CoverMotif.SCOPE -> R.drawable.cover_scope
        CoverMotif.MATH -> R.drawable.cover_math
        CoverMotif.BULB -> R.drawable.cover_bulb
        CoverMotif.PULSE -> R.drawable.cover_pulse
        CoverMotif.MAGNET -> R.drawable.cover_magnet
        CoverMotif.GEAR -> R.drawable.cover_gear
        CoverMotif.NETWORK -> R.drawable.cover_network
        CoverMotif.BALANCE -> R.drawable.cover_balance
        CoverMotif.INFINITY -> R.drawable.cover_infinity
        CoverMotif.LABYRINTH -> R.drawable.cover_labyrinth
        CoverMotif.YIN -> R.drawable.cover_yin
        CoverMotif.MIRROR -> R.drawable.cover_mirror
        CoverMotif.STAIRS -> R.drawable.cover_stairs
        CoverMotif.TREE -> R.drawable.cover_tree
        CoverMotif.DROP -> R.drawable.cover_drop
        CoverMotif.DREAM -> R.drawable.cover_dream
        CoverMotif.MAZEMIND -> R.drawable.cover_mazemind
        CoverMotif.QUILL -> R.drawable.cover_quill
        CoverMotif.BOOK -> R.drawable.cover_book
        CoverMotif.VIOLIN -> R.drawable.cover_violin
        CoverMotif.FAN -> R.drawable.cover_fan
        CoverMotif.DOG -> R.drawable.cover_dog
        CoverMotif.APPLE -> R.drawable.cover_apple
        CoverMotif.CHESS -> R.drawable.cover_chess
        CoverMotif.LAMP -> R.drawable.cover_lamp
        CoverMotif.UMBRELLA -> R.drawable.cover_umbrella
        CoverMotif.INK -> R.drawable.cover_ink
        CoverMotif.NIGHT, CoverMotif.CARDS, CoverMotif.BLOSSOM, CoverMotif.HEART,
        CoverMotif.SEA, CoverMotif.SPACE, CoverMotif.DESERT, CoverMotif.MOUNTAINS,
        CoverMotif.COMPASS, CoverMotif.SUN -> null
    }
