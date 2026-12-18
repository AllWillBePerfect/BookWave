package com.awbp.bookwave.core.ui.book

import com.awbp.bookwave.core.model.CoverMotif

internal enum class CoverDecoration {
    NONE, STARS, DIAMONDS, DOTS, ORBIT, RAYS, WAVES,
}

internal val CoverMotif.decoration: CoverDecoration
    get() = when (this) {
        CoverMotif.ROCKET, CoverMotif.UFO, CoverMotif.COMET, CoverMotif.GALAXY,
        CoverMotif.SATELLITE, CoverMotif.WAND, CoverMotif.UNICORN, CoverMotif.DREAM,
        CoverMotif.SCOPE, CoverMotif.TENT -> CoverDecoration.STARS

        CoverMotif.CROWN, CoverMotif.SHIELD, CoverMotif.SWORD, CoverMotif.CRYSTAL,
        CoverMotif.RINGS, CoverMotif.KEY, CoverMotif.MASK, CoverMotif.CHESS,
        CoverMotif.FAN -> CoverDecoration.DIAMONDS

        CoverMotif.LEAF, CoverMotif.BUTTERFLY, CoverMotif.SNOW, CoverMotif.RAIN,
        CoverMotif.MUSHROOM, CoverMotif.ROSE, CoverMotif.MUSIC, CoverMotif.POTION,
        CoverMotif.FLASK, CoverMotif.BALLOON, CoverMotif.GIFT, CoverMotif.UMBRELLA -> CoverDecoration.DOTS

        CoverMotif.PORTAL, CoverMotif.ATOM, CoverMotif.GLOBE, CoverMotif.INFINITY,
        CoverMotif.YIN, CoverMotif.BALANCE, CoverMotif.MIRROR, CoverMotif.CLOCK,
        CoverMotif.MAZEMIND -> CoverDecoration.ORBIT

        CoverMotif.BULB, CoverMotif.CANDLE, CoverMotif.LAMP, CoverMotif.STAR,
        CoverMotif.TREE,
        CoverMotif.EYE -> CoverDecoration.RAYS

        CoverMotif.WHALE, CoverMotif.WAVE, CoverMotif.ANCHOR, CoverMotif.BEACON,
        CoverMotif.DROP, CoverMotif.MAP, CoverMotif.SUITCASE -> CoverDecoration.WAVES

        else -> CoverDecoration.NONE
    }
