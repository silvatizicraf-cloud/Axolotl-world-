package com.example.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class GamePersistence(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): GameDatabase {
        val raw = prefs.getString(DB_KEY, null)
        if (!raw.isNullOrBlank()) {
            try {
                val root = JSONObject(raw)
                val accArr = root.optJSONArray("accounts")
                if (accArr != null && accArr.length() > 0) {
                    val accounts = mutableListOf<AccountSave>()
                    for (i in 0 until accArr.length()) {
                        accounts.add(parseAccount(accArr.getJSONObject(i)))
                    }
                    val active = root.optInt("activeIdx", 0).coerceIn(0, accounts.lastIndex)
                    return GameDatabase(active, accounts)
                }
            } catch (_: Exception) {
                // Fall back to a fresh default account
            }
        }
        return GameDatabase(0, mutableListOf(GameCatalog.freshSave("Cuenta 1")))
    }

    fun save(db: GameDatabase) {
        try {
            val root = JSONObject()
            root.put("activeIdx", db.activeIdx)
            val arr = JSONArray()
            db.accounts.forEach { arr.put(serializeAccount(it)) }
            root.put("accounts", arr)
            prefs.edit().putString(DB_KEY, root.toString()).apply()
        } catch (_: Exception) {
            // Ignore write errors gracefully
        }
    }

    private fun serializeAccount(a: AccountSave): JSONObject = JSONObject().apply {
        put("id", a.id)
        put("name", a.name)
        put("avatarSp", a.avatarSp)
        put("friendCode", a.friendCode)
        put("coins", a.coins.toDouble())
        put("crystals", a.crystals)
        put("capacity", a.capacity)
        put("capUpgrades", a.capUpgrades)
        put("theme", a.theme)
        put("unlockedThemes", JSONArray(a.unlockedThemes))
        put("unlockedDecor", JSONArray(a.unlockedDecor))
        put("placedDecor", JSONArray().apply {
            a.placedDecor.forEach { d ->
                put(JSONObject().put("id", d.id).put("x", d.x.toDouble()).put("y", d.y.toDouble()))
            }
        })
        put("unlockedAcc", JSONArray(a.unlockedAcc))
        put("discovered", JSONArray(a.discovered))
        put("eggBag", JSONArray(a.eggBag))
        put("placedEggs", JSONArray().apply {
            a.placedEggs.forEach { e ->
                put(JSONObject().apply {
                    put("uid", e.uid)
                    put("typeId", e.typeId)
                    put("x", e.x.toDouble())
                    put("y", e.y.toDouble())
                    put("progress", e.progress.toDouble())
                    put("maxTime", e.maxTime.toDouble())
                })
            }
        })
        put("foodBag", JSONObject().apply {
            a.foodBag.forEach { (k, v) -> put(k, v) }
        })
        put("activeFood", a.activeFood)
        put("notifsEnabled", a.notifsEnabled)
        put("notifications", JSONArray(a.notifications))
        put("myStock", JSONArray().apply {
            a.myStock.forEach { s ->
                put(JSONObject().put("giveLabel", s.giveLabel).put("wantId", s.wantId))
            }
        })
        put("friends", JSONArray().apply {
            a.friends.forEach { f -> put(serializeFriend(f)) }
        })
        put("axolotls", JSONArray().apply {
            a.axolotls.forEach { p -> put(serializePet(p)) }
        })
        put("festivalClaimed", a.festivalClaimed)
        put("filterLevel", a.filterLevel)
        put("medicineBag", a.medicineBag)
        put("avatarHairHex", a.avatarHairHex)
        put("avatarOutfitHex", a.avatarOutfitHex)
        put("avatarSkinHex", a.avatarSkinHex)
        put("avatarHatKind", a.avatarHatKind)
    }

    private fun serializeFriend(f: FriendProfile): JSONObject = JSONObject().apply {
        put("code", f.code)
        put("name", f.name)
        put("avatarSp", f.avatarSp)
        put("theme", f.theme)
        put("placedDecor", JSONArray().apply {
            f.placedDecor.forEach { d ->
                put(JSONObject().put("id", d.id).put("x", d.x.toDouble()).put("y", d.y.toDouble()))
            }
        })
        put("pets", JSONArray().apply { f.pets.forEach { put(serializePet(it)) } })
        put("decors", JSONArray(f.decors))
        put("themes", JSONArray(f.themes))
        put("chat", JSONArray().apply {
            f.chat.forEach { m ->
                put(JSONObject().apply {
                    put("who", m.who)
                    put("text", m.text)
                    if (m.imageUri != null) put("imageUri", m.imageUri)
                    put("time", m.time)
                })
            }
        })
    }

    private fun serializePet(p: AxolotlPet): JSONObject = JSONObject().apply {
        put("uid", p.uid)
        put("speciesId", p.speciesId)
        put("nickname", p.nickname)
        put("level", p.level)
        put("xp", p.xp)
        put("hunger", p.hunger.toDouble())
        put("energy", p.energy.toDouble())
        put("fun", p.funStat.toDouble())
        put("friendship", p.friendship.toDouble())
        put("health", p.health.toDouble())
        put("accessory", p.accessory)
        put("sick", p.sick)
        put("memory", p.memory)
        put("x", p.x.toDouble())
        put("y", p.y.toDouble())
        put("vx", p.vx.toDouble())
        put("vy", p.vy.toDouble())
        put("dir", p.dir)
        put("action", p.action)
        put("phase", p.phase.toDouble())
    }

    private fun parseAccount(o: JSONObject): AccountSave {
        val foodBag = mutableMapOf("atun" to 0, "fiambre" to 0, "tiburon" to 0)
        o.optJSONObject("foodBag")?.let { fb ->
            val keys = fb.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                foodBag[k] = fb.optInt(k, 0)
            }
        }
        return AccountSave(
            id = o.optString("id", "acc_${System.currentTimeMillis()}"),
            name = o.optString("name", "Cuenta 1"),
            avatarSp = o.optString("avatarSp", "lulu"),
            friendCode = o.optString("friendCode", GameCatalog.mkFriendCode()),
            coins = o.optDouble("coins", 950.0).toFloat(),
            crystals = o.optInt("crystals", 8),
            capacity = o.optInt("capacity", 6),
            capUpgrades = o.optInt("capUpgrades", 0),
            theme = o.optString("theme", "pastel"),
            unlockedThemes = parseStringList(o.optJSONArray("unlockedThemes"), listOf("pastel")),
            unlockedDecor = parseStringList(o.optJSONArray("unlockedDecor"), listOf("coral")),
            placedDecor = parseDecorList(o.optJSONArray("placedDecor")),
            unlockedAcc = parseStringList(o.optJSONArray("unlockedAcc"), listOf("none")),
            discovered = parseStringList(o.optJSONArray("discovered"), listOf("lulu")),
            eggBag = parseStringList(o.optJSONArray("eggBag"), emptyList()),
            placedEggs = parseEggList(o.optJSONArray("placedEggs")),
            foodBag = foodBag,
            activeFood = o.optString("activeFood", "worm"),
            notifsEnabled = o.optBoolean("notifsEnabled", true),
            notifications = parseStringList(o.optJSONArray("notifications"), listOf("¡Bienvenido a Axolotl World!")),
            myStock = parseStockList(o.optJSONArray("myStock")),
            friends = parseFriendList(o.optJSONArray("friends")),
            axolotls = parsePetList(o.optJSONArray("axolotls")).ifEmpty {
                mutableListOf(AxolotlPet(1L, "lulu", "Lulú"))
            },
            festivalClaimed = o.optBoolean("festivalClaimed", false),
            filterLevel = o.optInt("filterLevel", 0).coerceIn(0, GameCatalog.MAX_FILTER_LEVEL),
            medicineBag = o.optInt("medicineBag", 0).coerceAtLeast(0),
            avatarHairHex = o.optString("avatarHairHex", "#5CE1E6"),
            avatarOutfitHex = o.optString("avatarOutfitHex", "#FF8FC0"),
            avatarSkinHex = o.optString("avatarSkinHex", "#FFE0C4"),
            avatarHatKind = o.optString("avatarHatKind", "none"),
        )
    }

    private fun parseStringList(arr: JSONArray?, fallback: List<String>): MutableList<String> {
        if (arr == null) return fallback.toMutableList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) list.add(arr.optString(i))
        return list
    }

    private fun parseDecorList(arr: JSONArray?): MutableList<PlacedDecor> {
        val list = mutableListOf<PlacedDecor>()
        if (arr == null) return list
        for (i in 0 until arr.length()) {
            val d = arr.optJSONObject(i) ?: continue
            list.add(PlacedDecor(d.optString("id", "coral"), d.optDouble("x", 80.0).toFloat(), d.optDouble("y", 222.0).toFloat()))
        }
        return list
    }

    private fun parseEggList(arr: JSONArray?): MutableList<PlacedEgg> {
        val list = mutableListOf<PlacedEgg>()
        if (arr == null) return list
        for (i in 0 until arr.length()) {
            val e = arr.optJSONObject(i) ?: continue
            list.add(
                PlacedEgg(
                    uid = e.optLong("uid", System.currentTimeMillis() + i),
                    typeId = e.optString("typeId", "egg_pastel"),
                    x = e.optDouble("x", 180.0).toFloat(),
                    y = e.optDouble("y", 220.0).toFloat(),
                    progress = e.optDouble("progress", 0.0).toFloat(),
                    maxTime = e.optDouble("maxTime", 14.0).toFloat(),
                )
            )
        }
        return list
    }

    private fun parseStockList(arr: JSONArray?): MutableList<MyStockItem> {
        val list = mutableListOf<MyStockItem>()
        if (arr == null) return list
        for (i in 0 until arr.length()) {
            val s = arr.optJSONObject(i) ?: continue
            list.add(MyStockItem(s.optString("giveLabel", ""), s.optString("wantId", "lulu")))
        }
        return list
    }

    private fun parseFriendList(arr: JSONArray?): MutableList<FriendProfile> {
        val list = mutableListOf<FriendProfile>()
        if (arr == null) return list
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i) ?: continue
            val chat = mutableListOf<ChatMessage>()
            val cArr = f.optJSONArray("chat")
            if (cArr != null) {
                for (j in 0 until cArr.length()) {
                    val m = cArr.optJSONObject(j) ?: continue
                    val uri = m.optString("imageUri", "").ifBlank { null }
                    chat.add(ChatMessage(m.optString("who", "them"), m.optString("text", ""), uri, m.optString("time", "")))
                }
            }
            list.add(
                FriendProfile(
                    code = f.optString("code", "AXO-1001"),
                    name = f.optString("name", "Amigo"),
                    avatarSp = f.optString("avatarSp", "lulu"),
                    theme = f.optString("theme", "pastel"),
                    placedDecor = parseDecorList(f.optJSONArray("placedDecor")),
                    pets = parsePetList(f.optJSONArray("pets")),
                    decors = parseStringList(f.optJSONArray("decors"), emptyList()),
                    themes = parseStringList(f.optJSONArray("themes"), listOf("pastel")),
                    chat = chat,
                )
            )
        }
        return list
    }

    private fun parsePetList(arr: JSONArray?): MutableList<AxolotlPet> {
        val list = mutableListOf<AxolotlPet>()
        if (arr == null) return list
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            list.add(
                AxolotlPet(
                    uid = p.optLong("uid", System.currentTimeMillis() + i),
                    speciesId = p.optString("speciesId", "lulu"),
                    nickname = p.optString("nickname", "Lulú"),
                    level = p.optInt("level", 1),
                    xp = p.optInt("xp", 0),
                    hunger = p.optDouble("hunger", 88.0).toFloat(),
                    energy = p.optDouble("energy", 95.0).toFloat(),
                    funStat = p.optDouble("fun", 86.0).toFloat(),
                    friendship = p.optDouble("friendship", 70.0).toFloat(),
                    health = p.optDouble("health", 100.0).toFloat().coerceIn(0f, 100f),
                    accessory = p.optString("accessory", "none"),
                    sick = p.optBoolean("sick", false),
                    memory = p.optString("memory", "Su primer día en Pueblo Burbuja"),
                    x = p.optDouble("x", 215.0).toFloat(),
                    y = p.optDouble("y", 150.0).toFloat(),
                    vx = p.optDouble("vx", 0.42).toFloat(),
                    vy = p.optDouble("vy", 0.08).toFloat(),
                    dir = p.optInt("dir", 1),
                    action = p.optString("action", "swim"),
                    phase = p.optDouble("phase", 0.0).toFloat(),
                )
            )
        }
        return list
    }

    companion object {
        private const val PREFS_NAME = "axolotl_world_prefs"
        private const val DB_KEY = "axolotl_world_v5_save"
    }
}
