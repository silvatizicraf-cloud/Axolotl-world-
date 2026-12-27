package com.example.game

import kotlin.random.Random

object GameCatalog {
    const val WORLD_W = 440f
    const val WORLD_H = 260f

    const val MEDICINE_COST = 120
    const val MAX_FILTER_LEVEL = 3

    data class FilterLevelInfo(
        val level: Int,
        val name: String,
        val cost: Int,
        val rateLabel: String,
        val desc: String,
    )

    val FILTER_LEVELS: List<FilterLevelInfo> = listOf(
        FilterLevelInfo(
            level = 1,
            name = "Filtro Básico Nv.1",
            cost = 800,
            rateLabel = "1 de cada 2 veces",
            desc = "Absorbe agua amarilla 1 de cada 2 veces y mejora la salud. No limpia restos de comida ni popó.",
        ),
        FilterLevelInfo(
            level = 2,
            name = "Filtro Pro Nv.2",
            cost = 1200,
            rateLabel = "2 de cada 3 veces",
            desc = "Absorbe agua amarilla 2 de cada 3 veces y acelera la salud. No limpia restos de comida ni popó.",
        ),
        FilterLevelInfo(
            level = 3,
            name = "Filtro Maestro Nv.3",
            cost = 1800,
            rateLabel = "4 a 5 de cada 5 veces",
            desc = "Absorbe agua amarilla de 4 a 5 veces cada 5 y mejora mucho la salud. No limpia restos de comida ni popó.",
        ),
    )

    fun filterInfo(level: Int): FilterLevelInfo? = FILTER_LEVELS.find { it.level == level }

    val SPECIES: List<Species> = listOf(
        sp("lulu", "#1", "Lulú", "Rosa clásico", "Común", "Pueblo Burbuja", "Juguetona", "#ff9ac6", "#ffd7e9", "#ff4593", "#731c4c", "#1d1030", "Huevo Pastel"),
        sp("perlita", "#2", "Perlita", "Albino perla", "Común", "Pueblo Burbuja", "Tranquilo", "#f8fafc", "#ffffff", "#fb7185", "#64748b", "#e11d48", "Huevo Pastel"),
        sp("coral", "#3", "Coral", "Naranja arrecife", "Común", "Arrecife", "Curioso", "#ff8d6b", "#ffd3c4", "#e04322", "#6e2011", "#2b0f0a", "Huevo Pastel"),
        sp("durazno", "#4", "Durazno", "Melocotón", "Común", "Pueblo Burbuja", "Sociable", "#ffb38a", "#ffe3d1", "#ff6b4a", "#7a311e", "#2b130c", "Huevo Pastel"),
        sp("nube", "#5", "Nube", "Azul hielo", "Poco común", "Reino Helado", "Tranquilo", "#82ddff", "#d9f6ff", "#2598db", "#174973", "#0e2238", "Huevo Pastel/Marino"),
        sp("miel", "#6", "Miel", "Dorado miel", "Poco común", "Arrecife", "Glotón", "#ffd147", "#fff2b2", "#ff8800", "#6e3a00", "#2e1900", "Huevo Pastel"),
        sp("menta", "#7", "Menta", "Verde agua", "Poco común", "Jardín Sakura", "Artista", "#6ef2c8", "#d4fff1", "#14b88a", "#0f5242", "#082e24", "Huevo Marino"),
        sp("carbon", "#8", "Carbón", "Negro clásico", "Poco común", "Minas", "Tímido", "#475569", "#94a3b8", "#1e293b", "#0f172a", "#f8fafc", "Huevo Marino"),
        sp("turquesa", "#9", "Turquesa", "Cian tropical", "Poco común", "Arrecife", "Explorador", "#2dd4bf", "#ccfbf1", "#0d9488", "#115e59", "#042f2e", "Huevo Marino"),
        sp("uvita", "#10", "Uvita", "Lavanda suave", "Raro", "Jardín Sakura", "Dormilón", "#c296ff", "#ebd9ff", "#803dff", "#411c78", "#1f0f3d", "Huevo Marino"),
        sp("limon", "#11", "Limón", "Amarillo neón", "Raro", "Bosque", "Travieso", "#bef264", "#ecfccb", "#65a30d", "#365314", "#1a2e05", "Huevo Marino"),
        sp("cereza", "#12", "Cereza", "Rojo rubí", "Raro", "Volcán", "Juguetona", "#f43f5e", "#fecdd3", "#be123c", "#4c0519", "#fff1f2", "Huevo Marino"),
        sp("brisa", "#13", "Brisa", "Celeste pastel", "Raro", "Reino Helado", "Tranquilo", "#93c5fd", "#eff6ff", "#3b82f6", "#1e3a8a", "#172554", "Huevo Marino"),
        sp("amatista", "#14", "Amatista", "Gema violeta", "Épico", "Minas", "Artista", "#a855f7", "#f3e8ff", "#e879f9", "#3b0764", "#fef08a", "Huevo Cósmico", "s"),
        sp("esmeralda", "#15", "Esmeralda", "Jade luminoso", "Épico", "Atlantis", "Explorador", "#10b981", "#d1fae5", "#34d399", "#064e3b", "#fef08a", "Huevo Cósmico", "s"),
        sp("cosmo", "#16", "Cosmo", "Galaxia profunda", "Épico", "Bosque", "Explorador", "#412a85", "#7c58c4", "#ff66cc", "#1c1042", "#fff39c", "Huevo Cósmico", "s"),
        sp("rainbow", "#17", "Rainbow", "Arcoíris vivo", "Épico", "Arrecife", "Sociable", "#ff80b5", "#fff5ba", "#48d9e8", "#4a1c5c", "#1e1533", "Huevo Cósmico", "sr"),
        sp("cristal", "#18", "Cristal", "Diamante puro", "Legendario", "Minas", "Tímido", "#99f6ec", "#ffffff", "#14d4c4", "#146666", "#0c3944", "Huevo Cósmico", "s"),
        sp("dragon", "#19", "Dragón", "Magma volcánico", "Legendario", "Volcán", "Travieso", "#ea580c", "#fed7aa", "#facc15", "#431407", "#fef08a", "Huevo Cósmico", "s"),
        sp("sombra", "#20", "Sombra", "Oscuro mítico", "Secreto", "Atlantis", "Misterioso", "#2d2745", "#514778", "#c44dff", "#110d21", "#ff80e5", "Huevo Cósmico", "s"),
        sp("ex1", "E#1", "Sakura Real", "Primavera", "Exclusivo", "Play Store", "Artista", "#fbcfe8", "#fff1f2", "#f472b6", "#831843", "#500724", "Huevo Evento", "se"),
        sp("ex2", "E#2", "Solsticio", "Verano", "Exclusivo", "Play Store", "Sociable", "#fde047", "#fef9c3", "#fb923c", "#713f12", "#422006", "Huevo Evento", "se"),
        sp("ex3", "E#3", "Calabaza", "Halloween", "Exclusivo", "Play Store", "Travieso", "#f97316", "#ffedd5", "#a855f7", "#431407", "#fde047", "Huevo Evento", "se"),
        sp("ex4", "E#4", "Copito", "Navidad", "Exclusivo", "Play Store", "Tranquilo", "#e0f2fe", "#ffffff", "#ef4444", "#0c4a6e", "#0f172a", "Huevo Evento", "se"),
        sp("ex5", "E#5", "Cupido", "San Valentín", "Exclusivo", "Play Store", "Juguetona", "#fb7185", "#ffe4e6", "#ffffff", "#881337", "#ffffff", "Huevo Evento", "se"),
        sp("ex6", "E#6", "Cyber-01", "Ciudad Neón", "Exclusivo", "Play Store", "Curioso", "#06b6d4", "#cffafe", "#ec4899", "#083344", "#fde047", "Huevo Evento", "se"),
        sp("ex7", "E#7", "Oro Imperial", "VIP", "Exclusivo", "Play Store", "Sociable", "#fbbf24", "#fef3c7", "#f59e0b", "#78350f", "#451a03", "Huevo Evento", "se"),
        sp("ex8", "E#8", "Ángel Marino", "Celestial", "Exclusivo", "Play Store", "Tranquilo", "#f5f3ff", "#ffffff", "#c4b5fd", "#4c1d95", "#6d28d9", "Huevo Evento", "se"),
        sp("ex9", "E#9", "Cap. Coral", "Tesoros", "Exclusivo", "Play Store", "Explorador", "#b91c1c", "#fecaca", "#fbbf24", "#450a0a", "#fef08a", "Huevo Evento", "se"),
        sp("ex10", "E#10", "Hada Loto", "Encantado", "Exclusivo", "Play Store", "Artista", "#86efac", "#f0fdf4", "#f472b6", "#14532d", "#831843", "Huevo Evento", "se"),
        sp("ex11", "E#11", "Glitch 404", "Secreto", "Exclusivo", "Play Store", "Misterioso", "#22d3ee", "#f472b6", "#a3e635", "#090d16", "#ff0055", "Huevo Evento", "se"),
        sp("ex12", "E#12", "Rey Aqualia", "Ancestral", "Exclusivo", "Play Store", "Sociable", "#3b82f6", "#dbeafe", "#fde047", "#1e3a8a", "#ffffff", "Huevo Evento", "se"),
    )

    val EGGS: List<EggType> = listOf(
        EggType("egg_pastel", "Huevo Pastel", "🥚", 800, 14f, "#ffb6d9", "#ff6fae", listOf("lulu", "perlita", "coral", "durazno", "nube", "miel")),
        EggType("egg_coral", "Huevo Marino", "💠", 1150, 18f, "#8ee8ff", "#3b82f6", listOf("nube", "menta", "carbon", "turquesa", "uvita", "limon", "cereza", "brisa")),
        EggType("egg_cosmic", "Huevo Cósmico", "🌟", 1800, 22f, "#623eb5", "#fde047", listOf("amatista", "esmeralda", "cosmo", "rainbow", "cristal", "dragon", "sombra")),
    )

    val FOODS: List<FoodType> = listOf(
        FoodType("worm", "Gusanos x1", "🪱", 1, 0, 0, "#f97316"),
        FoodType("atun", "Atún x2", "🐟", 2, 800, 6, "#38bdf8"),
        FoodType("fiambre", "Fiambre x3", "🥩", 3, 1200, 6, "#fb7185"),
        FoodType("tiburon", "Tiburón bebé x5", "🦈", 5, 2000, 6, "#94a3b8"),
    )

    val THEMES: List<TankTheme> = listOf(
        TankTheme("pastel", "Pastel Inicial", 0, "#58bdf2", "#3484c7", "#23528c", "#e3c798", "#f4dfba"),
        TankTheme("sakura", "Jardín Sakura", 850, "#f99bc9", "#9d5be0", "#5a2894", "#f2cef5", "#fce7ff"),
        TankTheme("neon", "Ciudad Neón", 1100, "#101b3d", "#1c2561", "#181342", "#312c7a", "#4f46e5"),
        TankTheme("galaxia", "Galaxia Cósmica", 1500, "#08081c", "#211245", "#130829", "#221840", "#433078"),
        TankTheme("tropical", "Arrecife Tropical", 900, "#22d3ee", "#06b6d4", "#0e7490", "#fde68a", "#fef3c7"),
        TankTheme("artico", "Reino Helado", 1000, "#bae6fd", "#60a5fa", "#1e40af", "#e0f2fe", "#ffffff"),
        TankTheme("volcan", "Volcán Submarino", 1300, "#7c2d12", "#9a3412", "#450a0a", "#292524", "#57534e"),
        TankTheme("atlantis", "Atlantis Dorada", 1450, "#1e3a8a", "#1d4ed8", "#172554", "#eab308", "#fde047"),
        TankTheme("biolum", "Bosque Nocturno", 1350, "#064e3b", "#0f172a", "#020617", "#134e4a", "#14b8a6"),
    )

    val DECORS: List<DecorItem> = listOf(
        DecorItem("coral", "Coral Arcoíris", "🪸", 800, "coral", "#ff6fae", "#fb923c"),
        DecorItem("sakura_t", "Árbol Sakura", "🌸", 950, "tree", "#f9a8d4", "#fbcfe8"),
        DecorItem("castle", "Castillo Real", "🏰", 1500, "castle", "#cbd5e1", "#ec4899"),
        DecorItem("crystal", "Cristal Mágico", "💎", 1100, "crystal", "#22d3ee", "#cffafe"),
        DecorItem("lantern", "Farol Acuático", "🏮", 850, "lantern", "#ef4444", "#fde047"),
        DecorItem("chest", "Cofre Pirata", "🪙", 1200, "chest", "#92400e", "#fde047"),
        DecorItem("d1", "Coral Azul", "🌊", 820, "coral", "#38bdf8", "#818cf8"),
        DecorItem("d4", "Bambú Acuático", "🎋", 840, "pillar", "#22c55e", "#86efac"),
        DecorItem("d5", "Columna Griega", "🏛️", 980, "pillar", "#e2e8f0", "#94a3b8"),
        DecorItem("d7", "Pino Nevado", "🎄", 1050, "tree", "#15803d", "#ffffff"),
        DecorItem("d10", "Hongo Luminoso", "🍄", 880, "mush", "#a855f7", "#fde047"),
        DecorItem("d13", "Geoda Amatista", "🔮", 1150, "crystal", "#a855f7", "#f3e8ff"),
        DecorItem("d25", "Concha Gigante", "🐚", 860, "shell", "#fbcfe8", "#fff1f2"),
        DecorItem("d27", "Ancla Marina", "⚓", 920, "anchor", "#64748b", "#cbd5e1"),
        DecorItem("d29", "Estatua Ajolote", "🗿", 1600, "statue", "#ff8ec7", "#ffd166"),
    )

    val ACCS: List<Accessory> = listOf(
        Accessory("none", "Ninguno", "❌", 0, "", "", "none"),
        Accessory("bow", "Lazo Rosa", "🎀", 800, "#ff4d94", "#be185d", "bow"),
        Accessory("crown", "Coronita Oro", "👑", 1200, "#ffd166", "#92400e", "crown"),
        Accessory("glasses", "Gafas Cool", "🕶️", 950, "#0f172a", "#94a3b8", "glasses"),
        Accessory("flower", "Flor Sakura", "🌺", 850, "#ff6fae", "#fde047", "flower"),
        Accessory("a1", "Corona Hielo", "❄️", 1300, "#7dd3fc", "#0284c7", "crown"),
        Accessory("a6", "Gafas Neón", "🟣", 1000, "#ec4899", "#22d3ee", "glasses"),
        Accessory("a11", "Gorrito Rana", "🐸", 1100, "#4ade80", "#14532d", "hat"),
        Accessory("a12", "Sombrero Mago", "🧙", 1150, "#6d28d9", "#fde047", "hat"),
        Accessory("a16", "Halo Ángel", "😇", 1400, "#fef08a", "#ffffff", "halo"),
        Accessory("a18", "Audífonos", "🎧", 1050, "#38bdf8", "#1e293b", "phones"),
    )

    val REGIONS: List<ExploreRegion> = listOf(
        ExploreRegion("reef", "Arrecife Arcoíris", "🐠", "#06b6d4", "#0e4a6f", "#fde68a", "Corales vibrantes. Suerte baja."),
        ExploreRegion("mines", "Minas Cristalinas", "💎", "#3b0764", "#120726", "#4c1d95", "Cuevas oscuras. Cristales muy raros."),
        ExploreRegion("sakura", "Jardín Sakura", "🌸", "#db2777", "#4c1d95", "#fbcfe8", "Pétalos mágicos. Tesoros lentos."),
        ExploreRegion("volcan", "Volcán Submarino", "🌋", "#991b1b", "#290909", "#44403c", "Lava y vapor. Huevos difíciles."),
        ExploreRegion("atlantis", "Atlantis Perdida", "🏛️", "#1e3a8a", "#09112b", "#ca8a04", "Ruinas antiguas. Raro hallar tesoros."),
    )

    val TITLE_DECORATIVE_PETS = listOf(
        AxolotlPet(uid = -1, speciesId = "lulu", nickname = "Lulú", x = 220f, y = 112f, dir = 1, action = "swim", phase = 0f, accessory = "none", hunger = 95f, health = 100f, moodEmoji = "☺️"),
        AxolotlPet(uid = -2, speciesId = "nube", nickname = "Nube", x = 310f, y = 132f, dir = -1, action = "swim", phase = 2f, accessory = "none", hunger = 95f, health = 100f),
        AxolotlPet(uid = -3, speciesId = "perlita", nickname = "Perlita", x = 58f, y = 148f, dir = 1, action = "swim", phase = 1.2f, accessory = "none", hunger = 95f, health = 100f),
        AxolotlPet(uid = -4, speciesId = "carbon", nickname = "Sombra", x = 88f, y = 202f, dir = 1, action = "sleep", phase = 0.5f, accessory = "none", hunger = 95f, health = 100f),
        AxolotlPet(uid = -5, speciesId = "miel", nickname = "Miel", x = 382f, y = 182f, dir = -1, action = "swim", phase = 3.5f, accessory = "none", hunger = 95f, health = 100f),
        AxolotlPet(uid = -6, speciesId = "ex1", nickname = "Mini", x = 408f, y = 216f, dir = -1, action = "sleep", phase = 2.8f, accessory = "none", hunger = 95f, health = 100f),
    )

    val CHAT_STICKERS = listOf("🩷", "🌸✨", "🫧", "🥳", "😢", "💀", "🥰", "👑", "😒")

    private fun sp(
        id: String, num: String, name: String, v: String, r: String, h: String, p: String,
        b: String, bl: String, g: String, o: String, e: String, egg: String, fl: String = ""
    ) = Species(
        id = id, num = num, name = name, variant = v, rarity = r, habitat = h, personality = p,
        bodyHex = b, bellyHex = bl, gillsHex = g, outlineHex = o, eyeHex = e, eggOrigin = egg,
        sparkle = fl.contains('s'), exclusive = fl.contains('e'), rainbow = fl.contains('r')
    )

    fun getSp(id: String): Species = SPECIES.find { it.id == id } ?: SPECIES.first()
    fun getAc(id: String): Accessory = ACCS.find { it.id == id } ?: ACCS.first()
    fun getFd(id: String): FoodType = FOODS.find { it.id == id } ?: FOODS.first()
    fun getEgg(id: String): EggType = EGGS.find { it.id == id } ?: EGGS.first()
    fun getTheme(id: String): TankTheme = THEMES.find { it.id == id } ?: THEMES.first()
    fun getDecor(id: String): DecorItem = DECORS.find { it.id == id } ?: DECORS.first()
    fun getRegion(id: String?): ExploreRegion = REGIONS.find { it.id == id } ?: REGIONS.first()

    fun mkFriendCode(): String = "AXO-${Random.nextInt(1000, 9999)}"

    fun freshSave(name: String): AccountSave = AccountSave(
        id = "acc_${System.currentTimeMillis()}_${Random.nextInt(10, 99)}",
        name = name,
        avatarSp = "lulu",
        friendCode = mkFriendCode(),
        coins = 950f,
        crystals = 8,
        capacity = 6,
        capUpgrades = 0,
        theme = "pastel",
        unlockedThemes = mutableListOf("pastel"),
        unlockedDecor = mutableListOf("coral"),
        placedDecor = mutableListOf(PlacedDecor("coral", 80f, 222f)),
        unlockedAcc = mutableListOf("none"),
        discovered = mutableListOf("lulu"),
        eggBag = mutableListOf("egg_pastel"),
        placedEggs = mutableListOf(),
        foodBag = mutableMapOf("atun" to 0, "fiambre" to 0, "tiburon" to 0),
        activeFood = "worm",
        notifsEnabled = true,
        notifications = mutableListOf("¡Bienvenido a Axolotl World!"),
        myStock = mutableListOf(),
        friends = mutableListOf(
            FriendProfile(
                code = "AXO-1001",
                name = "🌸 Sofía_AC",
                avatarSp = "uvita",
                theme = "sakura",
                placedDecor = mutableListOf(PlacedDecor("sakura_t", 90f, 222f), PlacedDecor("lantern", 320f, 222f)),
                pets = mutableListOf(
                    AxolotlPet(101L, "uvita", "Uvita", level = 4, accessory = "flower", hunger = 92f, energy = 90f, funStat = 88f, friendship = 95f, x = 140f, y = 135f, phase = 0.5f),
                    AxolotlPet(102L, "lulu", "Rosita", level = 3, accessory = "bow", hunger = 85f, energy = 80f, funStat = 90f, friendship = 80f, x = 280f, y = 165f, phase = 2.1f),
                ),
                decors = mutableListOf("sakura_t", "lantern"),
                themes = mutableListOf("sakura", "pastel"),
                chat = mutableListOf(ChatMessage("them", "¡Hola! ¿Cómo andan tus ajolotes? 🌸", null, "21:40")),
            ),
            FriendProfile(
                code = "AXO-2002",
                name = "💎 Lucas_Pro",
                avatarSp = "cristal",
                theme = "atlantis",
                placedDecor = mutableListOf(PlacedDecor("castle", 210f, 222f), PlacedDecor("crystal", 100f, 222f)),
                pets = mutableListOf(
                    AxolotlPet(201L, "cristal", "Diamante", level = 6, accessory = "crown", hunger = 95f, energy = 92f, funStat = 94f, friendship = 90f, x = 160f, y = 125f, phase = 1.2f),
                    AxolotlPet(202L, "cosmo", "Galax", level = 5, accessory = "glasses", hunger = 88f, energy = 85f, funStat = 89f, friendship = 85f, x = 310f, y = 170f, phase = 3.4f),
                ),
                decors = mutableListOf("castle", "crystal"),
                themes = mutableListOf("atlantis", "neon"),
                chat = mutableListOf(ChatMessage("them", "Che, todo subió a 800 monedas mínimo 😅 ¿Intercambiamos algo?", null, "21:42")),
            ),
        ),
        axolotls = mutableListOf(
            AxolotlPet(
                uid = 1L,
                speciesId = "lulu",
                nickname = "Lulú",
                level = 1,
                xp = 0,
                hunger = 88f,
                energy = 95f,
                funStat = 86f,
                friendship = 70f,
                accessory = "none",
                sick = false,
                memory = "Su primer día en Pueblo Burbuja",
                x = 215f,
                y = 150f,
                vx = 0.42f,
                vy = 0.08f,
                dir = 1,
                action = "swim",
                actionTimer = 160,
                phase = 0f,
            )
        ),
        festivalClaimed = false,
    )

    fun generateStockOffers(): MutableList<StockOffer> {
        val users = listOf("🌸 Sofía_AC", "💎 Lucas_Pro", "🌊 Mia_Burbuja", "🌌 CosmoRex", "🍓 Fresa_Pop")
        val pool = listOf("nube", "miel", "menta", "uvita", "limon", "cereza", "amatista", "cosmo", "rainbow", "cristal")
        val commonWant = listOf("lulu", "perlita", "coral", "durazno", "miel")
        val out = mutableListOf<StockOffer>()
        for (i in 0 until 4) {
            val u = users[i % users.size]
            val r = Random.nextFloat()
            when {
                r < 0.5f -> {
                    val gid = pool.random()
                    val wid = commonWant.random()
                    val gSp = getSp(gid)
                    out.add(
                        StockOffer(
                            user = u,
                            wType = "axolotl",
                            wId = wid,
                            wLabel = "Ajolote ${getSp(wid).name}",
                            gType = "axolotl",
                            gId = gid,
                            gLabel = "${gSp.name} (${gSp.rarity})",
                        )
                    )
                }
                r < 0.8f -> {
                    val gd = DECORS.random()
                    val wd = DECORS.take(5).random()
                    out.add(
                        StockOffer(
                            user = u,
                            wType = "decor",
                            wId = wd.id,
                            wLabel = wd.name,
                            gType = "decor",
                            gId = gd.id,
                            gLabel = gd.name,
                        )
                    )
                }
                else -> {
                    val gt = THEMES.drop(1).random()
                    out.add(
                        StockOffer(
                            user = u,
                            wType = "axolotl",
                            wId = "lulu",
                            wLabel = "Ajolote Lulú",
                            gType = "theme",
                            gId = gt.id,
                            gLabel = "Hábitat ${gt.name}",
                        )
                    )
                }
            }
        }
        return out
    }

    fun rarityBadgeColorHex(rarity: String): String = when (rarity.split(" ").first()) {
        "Común" -> "#64748b"
        "Poco" -> "#10b981"
        "Raro" -> "#3b82f6"
        "Épico" -> "#a855f7"
        "Legendario" -> "#f59e0b"
        "Secreto" -> "#ec4899"
        "Exclusivo" -> "#f59e0b"
        else -> "#64748b"
    }

    fun petTradeValue(sp: Species): Int = when (sp.rarity) {
        "Legendario" -> 1800
        "Épico" -> 1400
        "Raro" -> 1100
        else -> 800
    }
}
