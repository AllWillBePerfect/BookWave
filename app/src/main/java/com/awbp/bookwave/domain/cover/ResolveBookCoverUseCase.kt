package com.awbp.bookwave.domain.cover

import com.awbp.bookwave.core.model.CoverMotif

internal object ResolveBookCoverUseCase {
    private val separators = Regex("[^\\p{L}\\p{N}]+")
    private val neutral = listOf(
        CoverMotif.QUILL, CoverMotif.INK, CoverMotif.BOOK, CoverMotif.MOUNTAINS,
        CoverMotif.COMPASS, CoverMotif.SUN, CoverMotif.LEAF, CoverMotif.LAMP,
        CoverMotif.TREE, CoverMotif.HOURGLASS, CoverMotif.BIRD, CoverMotif.SEA,
    )

    private val keywords = buildMap {
        fun add(motif: CoverMotif, words: String) {
            words.split(' ').forEach { put(it, motif) }
        }

        add(CoverMotif.CARDS, "пиковая картеж poker")
        add(CoverMotif.BLOSSOM, "вишнев сад цветок цветы весна garden cherry flower")
        add(CoverMotif.HEART, "любов сердц влюбл романтик love heart")
        add(CoverMotif.SPACE, "космос планет солярис марсиан space planet")
        add(CoverMotif.NIGHT, "ноч сумерк night moon лун")
        add(CoverMotif.SEA, "море моря океан корабл остров капитан ocean island sea")
        add(CoverMotif.DESERT, "дюн пустын песк dune desert")
        add(CoverMotif.MOUNTAINS, "горы горах вершин альп mountain")
        add(CoverMotif.COMPASS, "путешеств приключен journey adventure")
        add(CoverMotif.SUN, "солнц рассвет закат sunrise sunset")

        add(CoverMotif.PINE, "лес сосн ель forest pine")
        add(CoverMotif.LEAF, "лист осен leaf autumn")
        add(CoverMotif.BUTTERFLY, "бабочк butterfly")
        add(CoverMotif.SNOW, "снег зим лед мороз snow winter")
        add(CoverMotif.RAIN, "дожд гроз rain storm")
        add(CoverMotif.BIRD, "птиц крыл bird wing")
        add(CoverMotif.WHALE, "кит моби whale moby")
        add(CoverMotif.FOX, "лисиц лиса fox")
        add(CoverMotif.MUSHROOM, "гриб mushroom")
        add(CoverMotif.WAVE, "волна волн tide wave")

        add(CoverMotif.LETTER, "письм почт mail letter")
        add(CoverMotif.RINGS, "свадьб брак невест wedding bride")
        add(CoverMotif.ROSE, "роза розы rose")
        add(CoverMotif.LOCK, "тайна секрет secret lock")
        add(CoverMotif.CUP, "чай кофейн кофе tea coffee")
        add(CoverMotif.HOME, "дом семья family home")
        add(CoverMotif.MUSIC, "музык мелоди песн music song")
        add(CoverMotif.BROKEN, "разлук измен печал grief broken")
        add(CoverMotif.GIFT, "подар дарить gift")
        add(CoverMotif.CANDLE, "свеч память воспомин candle memory")

        add(CoverMotif.ROCKET, "ракет космонавт rocket astronaut")
        add(CoverMotif.UFO, "нло пришель инопланет alien ufo")
        add(CoverMotif.ROBOT, "робот андроид robot android")
        add(CoverMotif.COMET, "комет метеор comet meteor")
        add(CoverMotif.GALAXY, "вселен галакт universe galaxy")
        add(CoverMotif.PORTAL, "портал параллель portal dimension")
        add(CoverMotif.CHIP, "кибер программ код cyber code")
        add(CoverMotif.SATELLITE, "спутник satellite")
        add(CoverMotif.STAR, "звезд star stars")
        add(CoverMotif.CITY, "город мегаполис city metropolis")

        add(CoverMotif.LENS, "детектив расследован шерлок холмс detective sherlock")
        add(CoverMotif.KEY, "ключ key")
        add(CoverMotif.EYE, "взгляд глаз наблюд eye watchful")
        add(CoverMotif.KNIFE, "нож убий murder knife")
        add(CoverMotif.MASK, "маск театр обман mask theatre")
        add(CoverMotif.HAT, "сыщик шпион агент spy agent")
        add(CoverMotif.PRINTS, "след преступлен crime trace")
        add(CoverMotif.SKULL, "смерт череп dead death skull")
        add(CoverMotif.CLOCK, "время час time clock")
        add(CoverMotif.DOOR, "двер комнат door room")

        add(CoverMotif.CROWN, "корол цар импер king queen empire")
        add(CoverMotif.FORT, "крепост замок castle fortress")
        add(CoverMotif.SWORD, "война битв меч war battle sword")
        add(CoverMotif.SHIELD, "рыцар защита knight shield")
        add(CoverMotif.TEMPLE, "рим афин антич древн rome temple")
        add(CoverMotif.SCROLL, "истор летопис history chronicle")
        add(CoverMotif.HELMET, "воин гладиатор легион legion warrior")
        add(CoverMotif.HOURGLASS, "век эпох песок hourglass century")
        add(CoverMotif.PYRAMID, "егип фараон egypt pyramid")
        add(CoverMotif.FLAG, "революц свобод побед revolution victory")

        add(CoverMotif.WAND, "маг волшеб заклин magic wizard")
        add(CoverMotif.DRAGON, "дракон змей dragon")
        add(CoverMotif.POTION, "зель ведьм алхим witch potion")
        add(CoverMotif.UNICORN, "единорог конь лошад horse unicorn")
        add(CoverMotif.CRYSTAL, "кристалл алмаз камень crystal diamond")
        add(CoverMotif.TOWER, "башн tower")
        add(CoverMotif.BOW, "стрела охот hunter arrow")
        add(CoverMotif.GHOST, "призрак дух ghost phantom")
        add(CoverMotif.WOLF, "волк оборот wolf")
        add(CoverMotif.CAT, "кот кошк cat feline")

        add(CoverMotif.TRAIN, "поезд железн вокзал train railway")
        add(CoverMotif.PLANE, "самолет небес полет plane flight")
        add(CoverMotif.MAP, "картограф дорог маршрут road map")
        add(CoverMotif.BALLOON, "воздуш шар balloon")
        add(CoverMotif.ANCHOR, "моряк порт якор pirate anchor")
        add(CoverMotif.BEACON, "маяк берег lighthouse coast")
        add(CoverMotif.TENT, "лагер поход camp tent")
        add(CoverMotif.SUITCASE, "отпуск странств багаж travel suitcase")
        add(CoverMotif.GLOBE, "мир земля globe world")
        add(CoverMotif.BIKE, "велосипед колес bike bicycle")

        add(CoverMotif.ATOM, "атом физик наук science physics")
        add(CoverMotif.DNA, "генет днк биолог dna biology")
        add(CoverMotif.FLASK, "хим опыт эксперимент chemistry experiment")
        add(CoverMotif.SCOPE, "телескоп астроном telescope astronomy")
        add(CoverMotif.MATH, "математ числ геометр math number")
        add(CoverMotif.BULB, "иде изобрет мысл idea invention")
        add(CoverMotif.PULSE, "медицин здоров врач доктор doctor health")
        add(CoverMotif.MAGNET, "магнит энерг magnet energy")
        add(CoverMotif.GEAR, "механ машин инженер engine machine")
        add(CoverMotif.NETWORK, "сет интернет данны network data")

        add(CoverMotif.BALANCE, "суд закон справедлив правосуд justice law")
        add(CoverMotif.INFINITY, "вечн бесконеч философ infinity eternity")
        add(CoverMotif.LABYRINTH, "лабиринт смысл выбор labyrinth maze")
        add(CoverMotif.YIN, "дзен дао гармони zen tao")
        add(CoverMotif.MIRROR, "зеркал отражен душ mirror soul")
        add(CoverMotif.STAIRS, "путь успех судьб path destiny")
        add(CoverMotif.TREE, "жизн мудрость древо life wisdom")
        add(CoverMotif.DROP, "вод тишин капл water silence")
        add(CoverMotif.DREAM, "сон сновид мечт dream sleep")
        add(CoverMotif.MAZEMIND, "разум психолог сознани mind psychology")

        add(CoverMotif.QUILL, "поэт стих перо poetry poet")
        add(CoverMotif.BOOK, "книг роман библиотек book novel")
        add(CoverMotif.VIOLIN, "скрип сонат симфон violin sonata")
        add(CoverMotif.FAN, "балет танц dance ballroom")
        add(CoverMotif.DOG, "собач собак песик dog puppy")
        add(CoverMotif.APPLE, "яблок плод apple fruit")
        add(CoverMotif.CHESS, "шахмат игрок chess gambit")
        add(CoverMotif.LAMP, "ламп фонар lamp lantern")
        add(CoverMotif.UMBRELLA, "зонт лондон umbrella london")
        add(CoverMotif.INK, "дневник запис мемуар diary journal")
    }

    operator fun invoke(title: String, author: String? = null): CoverMotif {
        val key = normalize(title)
        when (key) {
            "пиковая дама", "the queen of spades", "queen of spades" -> return CoverMotif.CARDS
            "белые ночи", "white nights" -> return CoverMotif.NIGHT
            "вокруг света за 80 дней", "вокруг света" -> return CoverMotif.COMPASS
            "преступление и наказание" -> return CoverMotif.BALANCE
            "451 по фаренгейту", "fahrenheit 451" -> return CoverMotif.BOOK
            "война и мир" -> return CoverMotif.SWORD
            "мастер и маргарита" -> return CoverMotif.CAT
            "маленький принц" -> return CoverMotif.SPACE
        }
        for (word in key.split(' ')) {
            keywords[word]?.let { return it }
            // Match inflected Russian words by their longest known stem.
            if (word.isNotEmpty() && word.first() in 'а'..'я') {
                for (length in minOf(word.length - 1, 12) downTo 3) {
                    keywords[word.take(length)]?.let { return it }
                }
            }
        }
        val hash = 31 * key.hashCode() + normalize(author.orEmpty()).hashCode()
        return neutral[(hash and Int.MAX_VALUE) % neutral.size]
    }

    private fun normalize(value: String) =
        value.lowercase().replace('ё', 'е').replace(separators, " ").trim()
}
