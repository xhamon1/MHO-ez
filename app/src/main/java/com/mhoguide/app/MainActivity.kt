@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.mhoguide.app

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.json.JSONArray

data class Build(val name: String, val weapons: List<String>, val element: String,
                 val armor: String, val skills: List<String>, val note: String)

private fun JSONArray.strs() = (0 until length()).map { getString(it) }

fun loadBuilds(ctx: Context): List<Build> {
    val arr = JSONArray(ctx.assets.open("builds.json").bufferedReader().readText())
    return (0 until arr.length()).map {
        val o = arr.getJSONObject(it)
        Build(o.getString("name"), o.getJSONArray("weapons").strs(), o.getString("element"),
            o.getString("armor"), o.getJSONArray("skills").strs(), o.getString("note"))
    }
}

private const val CDN = "https://img.gamewith.jp/"
val WEAPON_ICONS = mapOf(
    "Great Sword" to CDN + "img/5c7a4f0eba34d8ad5f96a2f0c08026fe.png",
    "Long Sword" to CDN + "img/5598294dbb9229c7344b5bb5fdf9b1c2.png",
    "Dual Blades" to CDN + "img/15ab1008996818b3232ef8fb42976094.png",
    "Hammer" to CDN + "article_tools/mhoutlanders/gacha/weapon_icon5.png",
    "Charge Blade" to CDN + "article_tools/mhoutlanders/gacha/weapon_icon10.png",
    "Lance" to CDN + "img/2d24e1a482ada690b7a236cfd412436e.png",
    "Heavy Bowgun" to CDN + "img/d19af964d28ad4dbe8d82de6f455e210.png",
    "Bow" to CDN + "img/704ac3ac33e262c8ca53c64570dfe888.png")
val ELEMENTS = listOf("Fire", "Water", "Thunder", "Ice", "Dragon")
val ELEMENT_COLOR = mapOf("Fire" to Color(0xFFE8623C), "Water" to Color(0xFF3F8EF0),
    "Thunder" to Color(0xFFE8C13C), "Ice" to Color(0xFF55D0E8), "Dragon" to Color(0xFF9C5CE0))
private fun elementIcon(e: String) = CDN + "article_tools/mhoutlanders/gacha/attr" +
    (ELEMENTS.indexOf(e) + 1) + ".png"

private val Gold = Color(0xFFE0B04A)
private val Bg = Color(0xFF111114)
private val Card = Color(0xFF1B1B20)
private val Card2 = Color(0xFF26262D)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val recs = loadRecs(this)
        val charRecs = loadCharRecs(this)
        val weapons = loadWeapons(this)
        val armors = loadArmors(this)
        val skills = loadSkills(this)
        val visages = loadVisages(this)
        val monsters = loadMonsters(this)
        val characters = loadCharacters(this)
        val buddies = loadBuddies(this)
        val armorSets = loadArmorSets(this)
        val prefs = getSharedPreferences("mho", MODE_PRIVATE)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Gold, background = Bg, surface = Card)) {
                Surface(color = Bg, modifier = Modifier.fillMaxSize()) { Root(recs, charRecs, weapons, armors, skills, visages, monsters, characters, buddies, armorSets, prefs) }
            }
        }
    }
}

@Composable
fun BuildsList(builds: List<Build>, prefs: SharedPreferences, onOpen: (Build) -> Unit) {
    var weapon by remember { mutableStateOf<String?>(null) }
    var element by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var onlyFav by remember { mutableStateOf(false) }
    val favs = remember { mutableStateListOf<String>().apply { addAll(prefs.getStringSet("favs", emptySet())!!) } }
    val weapons = remember { builds.flatMap { it.weapons }.filter { it != "Any" }.distinct() }
    val shown = builds.filter { b ->
        (weapon == null || "Any" in b.weapons || weapon in b.weapons) &&
        (element == null || b.element == element) &&
        (!onlyFav || b.name in favs) &&
        (query.isBlank() || listOf(b.name, b.armor, b.note, b.skills.joinToString()).any { it.contains(query, true) })
    }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(Modifier.fillMaxWidth().background(
                Brush.horizontalGradient(listOf(Color(0xFF3A2A0E), Card)), RoundedCornerShape(20.dp)).padding(20.dp)) {
                Text("MHO-ez", fontSize = 32.sp, fontWeight = FontWeight.Black, color = Gold)
                Text("MHO guides for noobs", color = Color(0xFFB8B8C0))
            }
        }
        item {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Search skills, armor, tips…") }, shape = RoundedCornerShape(14.dp))
        }
        item { Label("WEAPON") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(weapons) { w -> WeaponTile(w, weapon == w) { weapon = if (weapon == w) null else w } }
            }
        }
        item { Label("ELEMENT") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ELEMENTS) { e ->
                    Pill(e, ELEMENT_COLOR[e]!!, element == e, elementIcon(e)) { element = if (element == e) null else e }
                }
                item { Pill("★ Favorites", Gold, onlyFav, null) { onlyFav = !onlyFav } }
            }
        }
        item { Text("${shown.size} build(s)", color = Color(0xFF8E8E98), fontSize = 13.sp) }
        if (shown.isEmpty()) item {
            Text("No builds match. Try clearing a filter.", color = Color(0xFFB8B8C0))
        }
        items(shown, key = { it.name }) { b ->
            BuildCard(b, b.name in favs, { onOpen(b) }) {
                if (b.name in favs) favs.remove(b.name) else favs.add(b.name)
                prefs.edit().putStringSet("favs", favs.toSet()).apply()
            }
        }
    }
}

@Composable
fun Label(t: String) = Text(t, color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)

@Composable
fun WeaponTile(name: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.width(86.dp).background(if (selected) Card2 else Card, RoundedCornerShape(16.dp))
            .let { if (selected) it.then(Modifier) else it }
            .clickable(onClick = onClick).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(52.dp).background(Color(0xFF0D0D10), RoundedCornerShape(12.dp)), Alignment.Center) {
            AsyncImage(WEAPON_ICONS[name], name, Modifier.size(44.dp), contentScale = ContentScale.Fit)
        }
        Spacer(Modifier.height(6.dp))
        Text(name, fontSize = 11.sp, color = if (selected) Gold else Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 2,
            lineHeight = 13.sp)
    }
}

@Composable
fun Pill(text: String, color: Color, selected: Boolean, icon: String?, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(50),
        color = if (selected) color.copy(alpha = 0.25f) else Card,
        border = BorderStroke(1.dp, if (selected) color else Color(0xFF33333A))
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { AsyncImage(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
            Text(text, color = if (selected) color else Color.White, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun BuildCard(b: Build, fav: Boolean, onOpen: () -> Unit, onFav: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val accent = ELEMENT_COLOR[b.element] ?: Color(0xFF8E8E98)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(Card, RoundedCornerShape(18.dp))) {
        Box(Modifier.width(5.dp).fillMaxHeight().background(accent, RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)))
        Column(Modifier.padding(16.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(b.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (b.element in ELEMENTS) { AsyncImage(elementIcon(b.element), null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)) }
                        Text("${b.element} · " + b.weapons.joinToString().replace("Any", "All weapons"),
                            color = accent, fontSize = 13.sp)
                    }
                }
                Text(if (fav) "★" else "☆", fontSize = 26.sp, color = Gold, modifier = Modifier.clickable(onClick = onFav).padding(6.dp))
            }
            Label("ARMOR")
            b.armor.split(", ").forEach { Text("▸ $it", color = Color(0xFFD8D8E0), fontSize = 14.sp) }
            Label("SKILLS")
            b.skills.forEach {
                Text(it, color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().background(Card2, RoundedCornerShape(10.dp)).padding(10.dp, 8.dp))
            }
            Text("Open full guide ›", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onOpen))
            Text(if (open) "Hide tips ▲" else "Show tips & weapon ▼", color = Gold, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { open = !open })
            if (open) Text(b.note, color = Color(0xFFB8B8C0), fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

data class Weapon(val name: String, val type: String, val rarity: String, val attack: Int,
                  val affinity: String, val element: String, val elementValue: Int, val sharpness: String, val image: String)

fun loadWeapons(ctx: Context): List<Weapon> {
    val arr = JSONArray(ctx.assets.open("weapons.json").bufferedReader().readText())
    return (0 until arr.length()).map {
        val o = arr.getJSONObject(it)
        Weapon(o.getString("name"), o.getString("type"), o.getString("rarity"), o.getInt("attack"),
            o.getString("affinity"), o.getString("element"), o.getInt("elementValue"), o.getString("sharpness"), o.optString("image"))
    }
}

private val EXTRA_COLOR = mapOf("Poison" to Color(0xFF9BCB3C), "Paralysis" to Color(0xFFE8C13C),
    "Sleep" to Color(0xFF8EA0E8), "Blast" to Color(0xFFE88A3C), "None" to Color(0xFF8E8E98))
private val ALL_ELEM = ELEMENTS + listOf("Poison", "Paralysis", "Sleep", "Blast")
private fun statIcon(e: String): String? {
    val i = ALL_ELEM.indexOf(e); return if (i < 0) null else CDN + "article_tools/mhoutlanders/gacha/attr" + (i + 1) + ".png"
}
private fun sharpColor(s: String) = when (s) {
    "Blue" -> Color(0xFF4A90E8); "Green" -> Color(0xFF5CC85C); else -> Color(0xFF8E8E98)
}

@Composable
fun Root(recs: List<Rec>, charRecs: List<CharRec>, weapons: List<Weapon>, armors: List<Armor>, skills: SkillData, visages: VisageData,
         monsters: List<Monster>, characters: List<Character>, buddies: List<Buddy>, armorSets: List<ArmorSet>, prefs: SharedPreferences) {
    var tab by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            when (tab) {
                0 -> RecommendScreen(recs, prefs)
                1 -> CharactersTab(characters, charRecs)
                else -> DatabaseScreen(weapons, armors, skills, visages, monsters, characters, buddies, armorSets)
            }
        }
        Row(Modifier.fillMaxWidth().background(Card).navigationBarsPadding().padding(vertical = 6.dp)) {
            listOf("★" to "Builds", "♞" to "Characters", "☰" to "Database").forEachIndexed { i, (icon, label) ->
                Column(Modifier.weight(1f).clickable { tab = i }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(icon, fontSize = 22.sp, color = if (tab == i) Gold else Color(0xFF8E8E98))
                    Text(label, fontSize = 12.sp, color = if (tab == i) Gold else Color(0xFF8E8E98),
                        fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
fun WeaponsScreen(all: List<Weapon>) {
    var type by remember { mutableStateOf<String?>(null) }
    var elem by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val types = remember { all.map { it.type }.distinct() }
    val elems = remember { val present = all.map { it.element }.toSet(); ALL_ELEM.filter { it in present } }
    val shown = all.filter { (type == null || it.type == type) && (elem == null || it.element == elem) &&
        (query.isBlank() || it.name.contains(query, true)) }.sortedByDescending { it.attack }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Weapons", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Gold) }
        item { Text("All 291 weapons · max-upgrade stats", color = Color(0xFF8E8E98), fontSize = 12.sp) }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Search weapon name…") }, shape = RoundedCornerShape(14.dp)) }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(types) { t -> Pill(t, Gold, type == t, WEAPON_ICONS[t]) { type = if (type == t) null else t } } } }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(elems) { e -> val c = ELEMENT_COLOR[e] ?: EXTRA_COLOR[e] ?: Gold
                Pill(e, c, elem == e, statIcon(e)) { elem = if (elem == e) null else e } } } }
        item { Text("${shown.size} weapon(s)", color = Color(0xFF8E8E98), fontSize = 13.sp) }
        items(shown, key = { it.name + it.type }) { w -> WeaponCard(w) }
    }
}

@Composable
fun WeaponCard(w: Weapon) {
    val c = ELEMENT_COLOR[w.element] ?: EXTRA_COLOR[w.element] ?: Color(0xFF8E8E98)
    var failed by remember(w.name) { mutableStateOf(w.image.isBlank()) }
    Row(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(56.dp).background(Color(0xFF0D0D10), RoundedCornerShape(12.dp)), Alignment.Center) {
            if (failed) AsyncImage(WEAPON_ICONS[w.type], w.type, Modifier.size(42.dp))
            else AsyncImage("https://monsterhunteroutlanders.cc/images/weapons/db/" + w.image + ".webp", w.name,
                Modifier.size(52.dp), onError = { failed = true })
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(w.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
            Text("${w.type} · Rarity ${w.rarity}", color = Color(0xFF8E8E98), fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ATK ${w.attack}", color = Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("  Aff ${w.affinity}", color = Color(0xFFD8D8E0), fontSize = 13.sp)
                if (w.sharpness.isNotBlank()) Text("  ● ${w.sharpness}", color = sharpColor(w.sharpness), fontSize = 13.sp)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            statIcon(w.element)?.let { AsyncImage(it, w.element, Modifier.size(20.dp)) }
            Text(if (w.element == "None") "—" else "${w.element} ${w.elementValue}", color = c, fontSize = 12.sp)
        }
    }
}

data class Armor(val name: String, val part: String, val set: String, val setSkill: String,
                 val rarity: String, val defense: Int, val skills: List<String>, val image: String)

fun loadArmors(ctx: Context): List<Armor> {
    val arr = JSONArray(ctx.assets.open("armors.json").bufferedReader().readText())
    return (0 until arr.length()).map {
        val o = arr.getJSONObject(it)
        Armor(o.getString("name"), o.getString("part"), o.getString("set"), o.getString("setSkill"),
            o.getString("rarity"), o.getInt("defense"), o.getJSONArray("skills").strs(), o.getString("image"))
    }
}

@Composable
fun ArmorScreen(all: List<Armor>, sets: List<ArmorSet>) {
    var showSets by remember { mutableStateOf(false) }
    var part by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val parts = listOf("Head", "Chest", "Arms", "Waist", "Legs")
    val shown = all.filter { a -> (part == null || a.part == part) &&
        (query.isBlank() || listOf(a.name, a.set, a.setSkill, a.skills.joinToString()).any { it.contains(query, true) }) }
        .sortedByDescending { it.defense }
    val setShown = sets.filter { q -> query.isBlank() || q.name.contains(query, true) || q.setSkill.contains(query, true) ||
        q.skills.any { it.contains(query, true) } }.sortedByDescending { it.defense }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Armor", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Gold) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Pieces (${all.size})", Gold, !showSets, null) { showSets = false }
            Pill("Sets (${sets.size})", Gold, showSets, null) { showSets = true } } }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Search a skill, set or piece…") }, shape = RoundedCornerShape(14.dp)) }
        if (!showSets) {
            item { Text("Piece stats for 21 sets · max-upgrade", color = Color(0xFF8E8E98), fontSize = 12.sp) }
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(parts) { p -> Pill(p, Gold, part == p, null) { part = if (part == p) null else p } } } }
            item { Text("${shown.size} piece(s)", color = Color(0xFF8E8E98), fontSize = 13.sp) }
            items(shown, key = { it.name }) { a -> ArmorCard(a) }
        } else {
            item { Text("Set overview · headline skills and base defense per tier", color = Color(0xFF8E8E98), fontSize = 12.sp) }
            item { Text("${setShown.size} set(s)", color = Color(0xFF8E8E98), fontSize = 13.sp) }
            items(setShown, key = { it.name }) { q ->
                Column(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row { Text(q.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Color.White)
                        Text("DEF ${q.defense}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    Text("Set skill: ${q.setSkill} (${q.pieces} pcs)", color = Gold, fontSize = 13.sp)
                    Text(q.skills.joinToString("  ·  "), color = Color(0xFFD8D8E0), fontSize = 13.sp)
                }
            }
        }
    }
}

data class ArmorSet(val name: String, val setSkill: String, val pieces: Int, val skills: List<String>, val defense: Int)

fun loadArmorSets(ctx: Context): List<ArmorSet> {
    val arr = JSONArray(ctx.assets.open("armor_sets.json").bufferedReader().readText())
    return (0 until arr.length()).map {
        val o = arr.getJSONObject(it)
        ArmorSet(o.getString("name"), o.getString("setSkill"), o.getInt("pieces"), o.getJSONArray("skills").strs(), o.getInt("defense"))
    }
}

@Composable
fun ArmorCard(a: Armor) {
    Row(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(16.dp)).padding(12.dp)) {
        Box(Modifier.size(56.dp).background(Color(0xFF0D0D10), RoundedCornerShape(12.dp)), Alignment.Center) {
            if (a.image.isNotBlank()) GoldIcon(CDN + "article_tools/mhoutlanders/gacha/" + a.image + ".png", a.name, 52.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(a.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
            Text("${a.part} · ${a.set} · Rarity ${a.rarity} · DEF ${a.defense}", color = Color(0xFF8E8E98), fontSize = 12.sp)
            a.skills.forEach { Text("• $it", color = Color(0xFFD8D8E0), fontSize = 13.sp) }
            Text("Set: ${a.setSkill}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

data class Skill(val name: String, val maxLevel: Int, val effect: String)
data class SetSkill(val name: String, val pieces: Int, val bonus: String, val effect: String)
data class SkillData(val skills: List<Skill>, val sets: List<SetSkill>)

fun loadSkills(ctx: Context): SkillData {
    val root = org.json.JSONObject(ctx.assets.open("skills.json").bufferedReader().readText())
    val a = root.getJSONArray("skills"); val b = root.getJSONArray("sets")
    return SkillData(
        (0 until a.length()).map { val o = a.getJSONObject(it); Skill(o.getString("name"), o.getInt("maxLevel"), o.getString("effect")) },
        (0 until b.length()).map { val o = b.getJSONObject(it); SetSkill(o.getString("name"), o.getInt("pieces"), o.getString("bonus"), o.getString("effect")) })
}

@Composable
fun SkillsScreen(data: SkillData) {
    var showSets by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val skills = data.skills.filter { query.isBlank() || it.name.contains(query, true) || it.effect.contains(query, true) }
    val sets = data.sets.filter { query.isBlank() || it.name.contains(query, true) || it.bonus.contains(query, true) || it.effect.contains(query, true) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Skills", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Gold) }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Search a skill or effect…") }, shape = RoundedCornerShape(14.dp)) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Armor skills (${data.skills.size})", Gold, !showSets, null) { showSets = false }
            Pill("Set skills (${data.sets.size})", Gold, showSets, null) { showSets = true } } }
        if (!showSets) items(skills, key = { it.name }) { s ->
            Column(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row { Text(s.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Max Lv ${s.maxLevel}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                Text(s.effect, color = Color(0xFFB8B8C0), fontSize = 13.sp)
            }
        } else items(sets, key = { it.name }) { s ->
            Column(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row { Text(s.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Color.White)
                    Text("${s.pieces} pcs", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                Text(s.bonus, color = Color(0xFFD8D8E0), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(s.effect, color = Color(0xFFB8B8C0), fontSize = 13.sp)
            }
        }
    }
}

data class Visage(val name: String, val cost: Int, val sets: List<String>, val image: String)
data class VisageSet(val name: String, val count: Int, val two: String, val four: String)
data class VisageData(val visages: List<Visage>, val sets: List<VisageSet>)

fun loadVisages(ctx: Context): VisageData {
    val root = org.json.JSONObject(ctx.assets.open("visages.json").bufferedReader().readText())
    val a = root.getJSONArray("visages"); val b = root.getJSONArray("sets")
    return VisageData(
        (0 until a.length()).map { val o = a.getJSONObject(it); Visage(o.getString("name"), o.getInt("cost"), o.getJSONArray("sets").strs(), o.getString("image")) },
        (0 until b.length()).map { val o = b.getJSONObject(it); VisageSet(o.getString("name"), o.getInt("count"), o.getString("two"), o.getString("four")) })
}

@Composable
fun VisagesScreen(data: VisageData) {
    var showSets by remember { mutableStateOf(false) }
    var cost by remember { mutableStateOf<Int?>(null) }
    var query by remember { mutableStateOf("") }
    val list = data.visages.filter { v -> (cost == null || v.cost == cost) &&
        (query.isBlank() || v.name.contains(query, true) || v.sets.any { it.contains(query, true) }) }
        .sortedWith(compareByDescending<Visage> { it.cost }.thenBy { it.name })
    val sets = data.sets.filter { query.isBlank() || it.name.contains(query, true) || it.two.contains(query, true) || it.four.contains(query, true) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Visages", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Gold) }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Search a monster, set or effect…") }, shape = RoundedCornerShape(14.dp)) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Visages (${data.visages.size})", Gold, !showSets, null) { showSets = false }
            Pill("Sets (${data.sets.size})", Gold, showSets, null) { showSets = true } } }
        if (!showSets) {
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(4, 3, 1)) { c -> Pill("Cost $c", Gold, cost == c, null) { cost = if (cost == c) null else c } } } }
            items(list, key = { it.name }) { v ->
                Row(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).background(Color(0xFF0D0D10), RoundedCornerShape(12.dp)), Alignment.Center) {
                        GoldIcon(CDN + "img/" + v.image, v.name, 52.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Visage: ${v.name}", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                        Text(v.sets.joinToString("  ·  "), color = Color(0xFFB8B8C0), fontSize = 12.sp)
                    }
                    Text("Cost ${v.cost}", color = Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        } else items(sets, key = { it.name }) { s ->
            Column(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row { Text(s.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Color.White)
                    Text("${s.count} visages", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                Text("2-piece: ${s.two}", color = Color(0xFFD8D8E0), fontSize = 13.sp)
                if (s.four.isNotBlank()) Text(if (s.four.startsWith("1-piece")) s.four else "4-piece: ${s.four}", color = Color(0xFFB8B8C0), fontSize = 13.sp)
            }
        }
    }
}

data class Monster(val name: String, val image: String, val elements: List<Int>, val status: List<Int>, val parts: List<String>)

fun loadMonsters(ctx: Context): List<Monster> {
    val arr = JSONArray(ctx.assets.open("monsters.json").bufferedReader().readText())
    fun JSONArray.ints() = (0 until length()).map { getInt(it) }
    return (0 until arr.length()).map {
        val o = arr.getJSONObject(it)
        Monster(o.getString("name"), o.getString("image"), o.getJSONArray("elements").ints(), o.getJSONArray("status").ints(), o.getJSONArray("parts").strs())
    }
}

private val STATUS_NAMES = listOf("Poison", "Sleep", "Paralysis", "Blast", "Stun")

@Composable
fun MonstersScreen(all: List<Monster>) {
    var elem by remember { mutableStateOf<Int?>(null) }
    var query by remember { mutableStateOf("") }
    val shown = all.filter { m -> (elem == null || m.elements[elem!!] >= 3) &&
        (query.isBlank() || m.name.contains(query, true) || m.parts.any { it.contains(query, true) }) }
        .let { l -> if (elem == null) l else l.sortedByDescending { it.elements[elem!!] } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Monsters", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Gold) }
        item { Text("Large monsters · weakness ★ 1 to 3", color = Color(0xFF8E8E98), fontSize = 12.sp) }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Search monster or weak point…") }, shape = RoundedCornerShape(14.dp)) }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ELEMENTS.indices.toList()) { i -> val e = ELEMENTS[i]
                Pill("Weak to $e", ELEMENT_COLOR[e]!!, elem == i, elementIcon(e)) { elem = if (elem == i) null else i } } } }
        item { Text("${shown.size} monster(s)", color = Color(0xFF8E8E98), fontSize = 13.sp) }
        items(shown, key = { it.name }) { m ->
            Column(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(16.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).background(Color(0xFF0D0D10), RoundedCornerShape(12.dp)), Alignment.Center) {
                        AsyncImage(CDN + "img/" + m.image, m.name, Modifier.size(52.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(m.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                        Text("Weak points: " + m.parts.joinToString(", "), color = Color(0xFF8E8E98), fontSize = 12.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ELEMENTS.forEachIndexed { i, e ->
                        val r = m.elements[i]
                        Text("${e.take(1)} " + "★".repeat(r), color = if (r >= 3) ELEMENT_COLOR[e]!! else Color(0xFF6E6E78),
                            fontSize = 12.sp, fontWeight = if (r >= 3) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    STATUS_NAMES.forEachIndexed { i, n ->
                        val r = m.status[i]
                        Text("${n.take(3)} " + "★".repeat(r), color = if (r >= 3) (EXTRA_COLOR[n] ?: Gold) else Color(0xFF6E6E78),
                            fontSize = 12.sp, fontWeight = if (r >= 3) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}

data class Character(val name: String, val rarity: String, val weapon: String, val role: String, val element: String,
                     val attack: Int, val defense: Int, val elemental: Int, val how: String, val image: String,
                     val details: org.json.JSONObject? = null)

fun loadCharacters(ctx: Context): List<Character> {
    val arr = JSONArray(ctx.assets.open("characters.json").bufferedReader().readText())
    return (0 until arr.length()).map {
        val o = arr.getJSONObject(it)
        Character(o.getString("name"), o.getString("rarity"), o.getString("weapon"), o.getString("role"), o.getString("element"),
            o.getInt("attack"), o.getInt("defense"), o.getInt("elemental"), o.getString("how"), o.getString("image"), o.optJSONObject("details"))
    }
}

@Composable
fun CharactersList(all: List<Character>, onOpen: (Character) -> Unit) {
    var weapon by remember { mutableStateOf<String?>(null) }
    var role by remember { mutableStateOf<String?>(null) }
    var rarity by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val weapons = remember { all.map { it.weapon }.distinct() }
    val shown = all.filter { c -> (weapon == null || c.weapon == weapon) && (role == null || c.role == role) &&
        (rarity == null || c.rarity == rarity) && (query.isBlank() || c.name.contains(query, true)) }
        .sortedBy { if (it.name.startsWith("Fated")) 2 else if (it.rarity == "SSR") 0 else 1 }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Adventurers", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Gold) }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Search an adventurer…") }, shape = RoundedCornerShape(14.dp)) }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("SSR", "SR")) { r -> Pill(r, Gold, rarity == r, null) { rarity = if (rarity == r) null else r } }
            items(listOf("Assault", "Disruptor", "Support")) { r -> Pill(r, Gold, role == r, null) { role = if (role == r) null else r } } } }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(weapons) { w -> Pill(w, Gold, weapon == w, WEAPON_ICONS[w]) { weapon = if (weapon == w) null else w } } } }
        item { Text("${shown.size} adventurer(s)", color = Color(0xFF8E8E98), fontSize = 13.sp) }
        items(shown, key = { it.name }) { c ->
            val col = ELEMENT_COLOR[c.element] ?: Color(0xFF8E8E98)
            Row(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(16.dp)).clickable { if (c.details != null) onOpen(c) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(64.dp).background(Color(0xFF0D0D10), RoundedCornerShape(12.dp)), Alignment.Center) {
                    AsyncImage(CDN + "img/" + c.image, c.name, Modifier.size(60.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(8.dp))
                        Text(c.rarity, color = if (c.rarity == "SSR") Gold else Color(0xFF9C5CE0), fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(WEAPON_ICONS[c.weapon], c.weapon, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                        Text("${c.weapon} · ${c.role}", color = Color(0xFFB8B8C0), fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (c.element in ELEMENTS) { AsyncImage(elementIcon(c.element), null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)) }
                        Text(c.element, color = col, fontSize = 12.sp)
                        Text("  ATK ${c.attack}  DEF ${c.defense}" + if (c.elemental > 0) "  ELE ${c.elemental}" else "", color = Gold, fontSize = 12.sp)
                    }
                    Text(c.how, color = Color(0xFF8E8E98), fontSize = 11.sp)
                    if (c.details != null) Text("Tier ${c.details.optString("tier")}  ·  Open guide ›", color = Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

data class Buddy(val name: String, val tier: String, val type: String, val image: String, val note: String, val best: String, val how: String)

fun loadBuddies(ctx: Context): List<Buddy> {
    val arr = JSONArray(ctx.assets.open("buddies.json").bufferedReader().readText())
    return (0 until arr.length()).map {
        val o = arr.getJSONObject(it)
        Buddy(o.getString("name"), o.getString("tier"), o.getString("type"), o.getString("image"), o.getString("note"), o.getString("best"), o.getString("how"))
    }
}

@Composable
fun BuddiesScreen(all: List<Buddy>) {
    var tier by remember { mutableStateOf<String?>(null) }
    var type by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val order = listOf("SS", "S", "A", "B", "C")
    val shown = all.filter { b -> (tier == null || b.tier == tier) && (type == null || b.type == type) &&
        (query.isBlank() || b.name.contains(query, true) || b.note.contains(query, true) || b.best.contains(query, true)) }
        .sortedBy { order.indexOf(it.tier) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Buddies", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Gold) }
        item { Text("Tier list · Assault = Palico, Disruptor = Rutaco, Support = Trillan", color = Color(0xFF8E8E98), fontSize = 12.sp) }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Search a buddy or adventurer…") }, shape = RoundedCornerShape(14.dp)) }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(order) { t -> Pill(t, Gold, tier == t, null) { tier = if (tier == t) null else t } }
            items(listOf("Assault", "Disruptor", "Support")) { t -> Pill(t, Gold, type == t, null) { type = if (type == t) null else t } } } }
        item { Text("${shown.size} buddy(ies)", color = Color(0xFF8E8E98), fontSize = 13.sp) }
        items(shown, key = { it.name }) { b ->
            Row(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(16.dp)).padding(12.dp)) {
                Box(Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF0D0D10))) {
                    AsyncImage(CDN + "img/" + b.image, b.name, Modifier.requiredSize(76.dp).align(Alignment.BottomStart))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(b.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(b.tier, color = if (b.tier == "SS") Gold else Color(0xFF9C5CE0), fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(b.type, color = Color(0xFF8E8E98), fontSize = 12.sp)
                    }
                    Text(b.note, color = Color(0xFFD8D8E0), fontSize = 13.sp)
                    if (b.best.isNotBlank()) Text("Best with: ${b.best}", color = Gold, fontSize = 12.sp)
                    if (b.how.isNotBlank()) Text("Get: ${b.how}", color = Color(0xFF8E8E98), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun BuildsScreen(builds: List<Build>, prefs: SharedPreferences, skills: SkillData, weapons: List<Weapon>, visages: VisageData) {
    var selected by remember { mutableStateOf<Build?>(null) }
    val sel = selected
    if (sel == null) BuildsList(builds, prefs) { selected = it }
    else { BackHandler { selected = null }; BuildDetail(sel, skills, weapons, visages) { selected = null } }
}

private val LV_RE = Regex("^(.*?)\\s+Lv\\.?\\s?(\\d+)")
private val SET_RE = Regex("^(.*?)\\s*\\(set\\)")

@Composable
fun BuildDetail(b: Build, data: SkillData, weapons: List<Weapon>, visages: VisageData, onBack: () -> Unit) {
    val accent = ELEMENT_COLOR[b.element] ?: Gold
    val roman = Regex("\\s+[IVX]+$")
    val weapon = Regex("Weapon: (.*?) \\(").find(b.note)?.groupValues?.get(1)?.let { n ->
        weapons.firstOrNull { it.name.replace(roman, "").equals(n.replace(roman, ""), true) } }
    val visage = Regex("Visage: (.*?) \\(").find(b.note)?.groupValues?.get(1)?.let { n ->
        visages.visages.firstOrNull { it.name.equals(n, true) } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("‹ Back to builds", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp)) }
        item {
            Column(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(18.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(b.name, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (b.element in ELEMENTS) { AsyncImage(elementIcon(b.element), null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
                    Text("${b.element} · " + b.weapons.joinToString().replace("Any", "All weapons"), color = accent)
                }
            }
        }
        if (weapon != null) {
            item { Label("WEAPON") }
            item { WeaponCard(weapon) }
            item { Text("Stats shown at max upgrade; early tiers are lower.", color = Color(0xFF8E8E98), fontSize = 12.sp) }
        }
        if (visage != null) {
            item { Label("VISAGE") }
            item {
                Column(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(56.dp).background(Color(0xFF0D0D10), RoundedCornerShape(12.dp)), Alignment.Center) {
                            AsyncImage(CDN + "img/" + visage.image, visage.name, Modifier.size(52.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Visage: ${visage.name}", fontWeight = FontWeight.Bold, color = Color.White)
                            Text("Cost ${visage.cost}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    visage.sets.forEach { sn ->
                        val vs = visages.sets.firstOrNull { it.name == sn }
                        Text(sn + (if (vs != null) " · 2-piece: ${vs.two}" else ""), color = Color(0xFFB8B8C0), fontSize = 12.sp)
                    }
                }
            }
        }
        item { Label("ARMOR") }
        items(b.armor.split(", ")) { piece ->
            Text("▸ $piece", color = Color.White, modifier = Modifier.fillMaxWidth().background(Card, RoundedCornerShape(12.dp)).padding(12.dp))
        }
        item { Label("SKILLS AND WHAT THEY DO") }
        items(b.skills) { raw -> SkillRow(raw, data) }
        item { Label("TIPS") }
        item { Text(b.note, color = Color(0xFFD8D8E0), fontSize = 14.sp, lineHeight = 21.sp,
            modifier = Modifier.fillMaxWidth().background(Card, RoundedCornerShape(12.dp)).padding(14.dp)) }
    }
}

@Composable
fun SkillRow(raw: String, data: SkillData) {
    val set = SET_RE.find(raw)
    val lv = LV_RE.find(raw)
    val (title, badge, effect) = when {
        set != null -> { val n = set.groupValues[1]; val x = data.sets.firstOrNull { it.name.equals(n, true) }
            Triple(n, "Set bonus", x?.let { "${it.bonus}: ${it.effect}" }) }
        lv != null -> { val n = lv.groupValues[1]; val x = data.skills.firstOrNull { it.name.equals(n, true) }
            Triple("$n Lv${lv.groupValues[2]}", x?.let { "max Lv${it.maxLevel}" } ?: "", x?.effect) }
        else -> Triple(raw, "", null as String?)
    }
    Column(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(12.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row { Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
            if (badge.isNotBlank()) Text(badge, color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        if (effect != null) Text(effect, color = Color(0xFFB8B8C0), fontSize = 13.sp)
    }
}

@Composable
fun CharactersScreen(all: List<Character>) {
    var selected by remember { mutableStateOf<Character?>(null) }
    val sel = selected
    if (sel == null) CharactersList(all) { selected = it }
    else { BackHandler { selected = null }; CharacterDetail(sel) { selected = null } }
}

@Composable
fun CharacterDetail(c: Character, onBack: () -> Unit) {
    val d = c.details ?: return
    fun list(k: String): List<String> = d.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("‹ Back to adventurers", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp)) }
        item {
            Row(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(18.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(CDN + "img/" + c.image, c.name, Modifier.size(72.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(c.name, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text("${c.rarity} · ${c.weapon} · ${c.role} · ${c.element}", color = Color(0xFFB8B8C0), fontSize = 13.sp)
                    Text(d.optString("tiers"), color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        fun section(title: String, all: List<String>) {
            val lines = all.filter { it.isNotBlank() }
            if (lines.isEmpty()) return
            item { Label(title) }
            items(lines) { Text(it, color = Color(0xFFD8D8E0), fontSize = 14.sp, lineHeight = 20.sp,
                modifier = Modifier.fillMaxWidth().background(Card, RoundedCornerShape(12.dp)).padding(12.dp)) }
        }
        section("QUICK REVIEW", list("review"))
        section("CORE PASSIVE", listOf(d.optString("passive")))
        section("HOW TO PLAY", list("tips"))
        section("BEST INSIGHTS", list("insights"))
        section("BEST BUDDIES", listOf(d.optString("buddies")))
        section("BEST TEAM", listOf(d.optString("team")))
        if (d.has("gear")) section("GEAR AND VISAGE", listOf(d.optString("gear")))
    }
}

data class RecSkill(val name: String, val level: Int, val max: Int, val general: String, val detail: String, val next: String, val kind: String, val setBonus: Int, val levels: List<String> = emptyList())
data class RecArmor(val part: String, val name: String, val set: String, val defense: Int, val image: String, val skills: List<String>, val details: List<String> = emptyList())
data class RecSet(val name: String, val pieces: Int, val needed: Int, val active: Boolean, val text: String)
data class RecVisage(val name: String, val cost: Int, val image: String, val sets: List<String>, val stats: String = "", val coreEffect: String = "", val setFull: String = "")
data class VisageLine(val label: String, val text: String, val active: Boolean)
data class RecVisageEffect(val name: String, val count: Int, val needed: Int, val lines: List<VisageLine>)
data class RecWeapon(val name: String, val type: String, val rarity: String, val attack: Int, val affinity: String,
                     val element: String, val elementValue: Int, val image: String, val match: Int, val category: String)
data class Rec(val weapon: String, val element: String, val mode: String, val options: List<RecWeapon>, val armor: List<RecArmor>,
               val skills: List<RecSkill>, val sets: List<RecSet>, val defense: Int, val pattern: String, val visageCost: Int,
               val visages: List<RecVisage>, val visageEffects: List<RecVisageEffect>, val why: List<String>)
data class RecBuddy(val name: String, val tier: String, val type: String, val image: String, val note: String, val why: String, val match: Int)
data class CharRec(val name: String, val buddies: List<RecBuddy>, val recs: List<Rec>)

private fun JSONArray.objs() = (0 until length()).map { getJSONObject(it) }

fun parseRec(o: org.json.JSONObject): Rec = Rec(o.getString("weapon"), o.getString("element"), o.getString("mode"),
    o.getJSONArray("weaponOptions").objs().map { RecWeapon(it.getString("name"), it.getString("type"), it.getString("rarity"), it.getInt("attack"),
        it.getString("affinity"), it.getString("element"), it.getInt("elementValue"), it.optString("image"), it.getInt("match"), it.getString("category")) },
    o.getJSONArray("armor").objs().map { RecArmor(it.getString("part"), it.getString("name"), it.getString("set"), it.getInt("defense"), it.getString("image"), it.getJSONArray("skills").strs(), it.optJSONArray("details")?.strs() ?: emptyList()) },
    o.getJSONArray("skills").objs().map { RecSkill(it.getString("name"), it.getInt("level"), it.getInt("max"), it.getString("general"), it.getString("detail"), it.getString("next"), it.getString("kind"), it.getInt("setBonus"), it.optJSONArray("levels")?.strs() ?: emptyList()) },
    o.getJSONArray("sets").objs().map { RecSet(it.getString("name"), it.getInt("pieces"), it.getInt("needed"), it.getBoolean("active"), it.getString("text")) },
    o.getInt("defense"), o.getString("visagePattern"), o.getInt("visageCost"),
    o.getJSONArray("visages").objs().map { RecVisage(it.getString("name"), it.getInt("cost"), it.getString("image"), it.getJSONArray("sets").strs(), it.optString("stats"), it.optString("coreEffect"), it.optString("setFull")) },
    o.getJSONArray("visageEffects").objs().map { e -> RecVisageEffect(e.getString("name"), e.getInt("count"), e.getInt("needed"), e.getJSONArray("lines").objs().map { l -> VisageLine(l.getString("label"), l.getString("text"), l.getBoolean("active")) }) },
    o.getJSONArray("why").strs())

fun loadRecs(ctx: Context): List<Rec> =
    JSONArray(ctx.assets.open("recommend.json").bufferedReader().readText()).objs().map { parseRec(it) }

fun loadCharRecs(ctx: Context): List<CharRec> =
    JSONArray(ctx.assets.open("character_recs.json").bufferedReader().readText()).objs().map { o ->
        CharRec(o.getString("name"),
            o.getJSONArray("buddies").objs().map { RecBuddy(it.getString("name"), it.getString("tier"), it.getString("type"), it.getString("image"), it.getString("note"), it.getString("why"), it.getInt("match")) },
            o.getJSONArray("recs").objs().map { parseRec(it) })
    }

@Composable
fun SectionTitle(text: String) = Text(text, color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp,
    modifier = Modifier.padding(16.dp, 18.dp, 16.dp, 2.dp))

@Composable
fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Card2, RoundedCornerShape(12.dp)).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Black)
        Text(label, color = Color(0xFF8E8E98), fontSize = 11.sp)
    }
}

@Composable
fun ModePills(mode: String, onMode: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Pill("Non-Radiant monsters", Color(0xFF9A9AA6), mode == "normal", null) { onMode("normal") }
        Pill("Radiant monsters", Gold, mode == "radiant", null) { onMode("radiant") }
    }
}

fun LazyListScope.buildItems(rec: Rec, accent: Color) {
    val m = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
    val dim = Color(0xFF8E8E98)
    val normal = rec.options.filter { it.category == "normal" }
    val s0 = rec.options.filter { it.category == "s0" }
    item { SectionTitle("WEAPON OPTIONS") }
    item { Text("Match compares attack, element and affinity against the best weapon of this element.", color = dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
    fun optionCards(list: List<RecWeapon>, title: String) {
        if (list.isEmpty()) return
        item { Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(16.dp, 10.dp, 16.dp, 0.dp)) }
        items(list) { o ->
            Column(m, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("MATCH", color = dim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f).height(8.dp).background(Color(0xFF33333A), RoundedCornerShape(4.dp))) {
                        Box(Modifier.fillMaxWidth(o.match / 100f).fillMaxHeight().background(accent, RoundedCornerShape(4.dp)))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("${o.match}%", color = Gold, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
                WeaponCard(Weapon(o.name, o.type, o.rarity, o.attack, o.affinity, o.element, o.elementValue, "", o.image))
            }
        }
    }
    optionCards(s0, "Season 0 exclusive weapon")
    optionCards(normal, "Normal weapons")
    item { SectionTitle("ARMOR") }
    items(rec.armor) { a ->
        var open by remember { mutableStateOf(false) }
        Column(m.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Box(Modifier.size(56.dp).background(Color(0xFF0D0D10), RoundedCornerShape(12.dp)), Alignment.Center) {
                    if (a.image.isNotBlank()) GoldIcon(CDN + "article_tools/mhoutlanders/gacha/" + a.image + ".png", a.name, 52.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(a.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                    Text("${a.part} · ${a.set} · DEF ${a.defense} · Max rarity (gold)", color = dim, fontSize = 12.sp)
                    a.skills.forEach { Text("• $it", color = Color(0xFFD8D8E0), fontSize = 13.sp) }
                }
            }
            if (a.details.isNotEmpty()) Text(if (open) "Hide full description ▲" else "Full description ▼", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { open = !open })
            if (open) a.details.forEach { Text(it, color = Color(0xFFB8B8C0), fontSize = 12.sp, lineHeight = 17.sp) }
        }
    }
    item { SectionTitle("SKILLS AND WHAT THEY DO") }
    items(rec.skills) { s ->
        var open by remember { mutableStateOf(false) }
        val col = when (s.kind) { "element" -> accent; "weapon" -> Gold; else -> Color(0xFF9A9AA6) }
        Column(m.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text(s.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                Text("Lv. ${s.level}/${s.max}" + if (s.setBonus > 0) "  (+${s.setBonus} set)" else "", color = col, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(s.max) { i -> Box(Modifier.weight(1f).height(6.dp).background(if (i < s.level) col else Color(0xFF33333A), RoundedCornerShape(3.dp))) }
            }
            if (s.detail.isNotBlank()) Text(s.detail, color = Color(0xFFEDEDF2), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
            Text(if (open) "Hide full description ▲" else "Full description ▼", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { open = !open })
            if (open) {
                Text(s.general, color = dim, fontSize = 12.sp)
                s.levels.forEachIndexed { i, t ->
                    val cur = i + 1 == s.level
                    Row(Modifier.fillMaxWidth().background(if (cur) Color(0x33E0B04A) else Color.Transparent, RoundedCornerShape(8.dp)).padding(6.dp, 4.dp)) {
                        Text("Lv. ${i + 1}", color = if (cur) Gold else dim, fontWeight = if (cur) FontWeight.Black else FontWeight.Normal, fontSize = 12.sp, modifier = Modifier.width(46.dp))
                        Text(t, color = if (cur) Color.White else Color(0xFF9A9AA6), fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
                if (s.next.isNotBlank() && s.levels.isEmpty()) Text("Next level: ${s.next}", color = Color(0xFF6E6E78), fontSize = 12.sp)
            }
        }
    }
    if (rec.sets.isNotEmpty()) {
        item { SectionTitle("SET BONUSES") }
        items(rec.sets) { st ->
            Column(m.fillMaxWidth().background(Card, RoundedCornerShape(14.dp))) {
                Text("${st.name} (${st.pieces}/${st.needed})", color = Color(0xFFA6D86A), fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.fillMaxWidth().background(Color(0xFF2B3A1A), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)).padding(12.dp, 8.dp))
                Row(Modifier.padding(12.dp)) {
                    Text(if (st.active) "✓" else "⊘", color = if (st.active) Color(0xFF5CC85C) else dim, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
                    Text("[ ${st.needed}-Piece Set ] ${st.text}", color = if (st.active) Color(0xFFD8E8C0) else dim, fontSize = 13.sp)
                }
            }
        }
    }
    if (rec.visages.isNotEmpty()) {
    item { SectionTitle("VISAGE  ${rec.pattern}") }
    item { Text("Order: Core slot first, then the rest. Cost ${rec.visageCost}/12. Use Superior (gold) visages at max level. Proof of Mastery counts the Core slot visage as +1 in its set. Two visages of a set unlock its 2-piece bonus, four unlock the 4-piece bonus.",
        color = dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp)) }
    items(rec.visages) { v ->
        var open by remember { mutableStateOf(false) }
        Column(m.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).border(2.dp, Gold, RoundedCornerShape(12.dp)).background(Color(0xFF0D0D10), RoundedCornerShape(12.dp)), Alignment.Center) {
                    GoldIcon(CDN + "img/" + v.image, v.name, 52.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text((if (v === rec.visages.first()) "CORE SLOT · " else "") + "Visage: ${v.name}", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                    Text(v.sets.joinToString("  ·  "), color = Color(0xFFB8B8C0), fontSize = 12.sp)
                }
                Text("Cost ${v.cost}", color = Gold, fontWeight = FontWeight.Bold)
            }
            if (v.stats.isNotBlank()) Text(v.stats, color = Color(0xFFD8D8E0), fontSize = 12.sp)
            if (v.coreEffect.isNotBlank()) Text(v.coreEffect, color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            if (v.setFull.isNotBlank()) Text(if (open) "Hide full description ▲" else "Full description ▼", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { open = !open })
            if (open) Text("Set effects: ${v.setFull}", color = Color(0xFFB8B8C0), fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
    item { Text("Active visage set bonuses", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(16.dp, 10.dp, 16.dp, 0.dp)) }
    items(rec.visageEffects) { e ->
        Column(m.fillMaxWidth().background(Card, RoundedCornerShape(14.dp))) {
            Text("${e.name} (${e.count}/${e.needed})", color = Color(0xFFA6D86A), fontWeight = FontWeight.Bold, fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().background(Color(0xFF2B3A1A), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)).padding(12.dp, 8.dp))
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                e.lines.forEach { l ->
                    Row {
                        Text(if (l.active) "✓" else "⊘", color = if (l.active) Color(0xFF5CC85C) else dim, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
                        Text("${l.label} ${l.text}", color = if (l.active) Color(0xFFD8E8C0) else dim, fontSize = 13.sp)
                    }
                }
            }
        }
    }
    }
    item { SectionTitle("WHY THIS BUILD") }
    items(rec.why) { w ->
        Text(w, color = Color(0xFFD8D8E0), fontSize = 14.sp, lineHeight = 20.sp, modifier = m.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(12.dp))
    }
    item { Text("Computed from armor of rarity 11 and above (max upgrade), weapon, skill and visage data in this app. Visage core effects are included only for the visages where the effect is known.",
        color = Color(0xFF6E6E78), fontSize = 11.sp, modifier = Modifier.padding(16.dp, 12.dp)) }
}

@Composable
fun RecommendScreen(recs: List<Rec>, prefs: SharedPreferences) {
    val weapons = remember { recs.map { it.weapon }.distinct() }
    var weapon by remember { mutableStateOf(prefs.getString("sel_w", null)?.takeIf { it in weapons } ?: weapons.first()) }
    var element by remember { mutableStateOf(prefs.getString("sel_e", null)?.takeIf { it in ELEMENTS } ?: "Fire") }
    var mode by remember { mutableStateOf(prefs.getString("sel_m", null)?.takeIf { it == "normal" || it == "radiant" } ?: "radiant") }
    val rec = recs.firstOrNull { it.weapon == weapon && it.element == element && it.mode == mode }
    val accent = ELEMENT_COLOR[element] ?: Gold
    val m = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        stickyHeader {
            Column(Modifier.fillMaxWidth().background(Bg).padding(16.dp, 8.dp, 16.dp, 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MHO-ez", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Gold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(weapons) { w -> Pill(w, Gold, weapon == w, WEAPON_ICONS[w]) { weapon = w; prefs.edit().putString("sel_w", w).apply() } }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ELEMENTS) { e -> Pill(e, ELEMENT_COLOR[e]!!, element == e, elementIcon(e)) { element = e; prefs.edit().putString("sel_e", e).apply() } }
                }
                ModePills(mode) { mode = it; prefs.edit().putString("sel_m", it).apply() }
            }
        }
        if (rec == null) { item { Text("No build for this selection.", color = Color(0xFFB8B8C0), modifier = m) }; return@LazyColumn }
        item {
            Column(m.fillMaxWidth().background(Card, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(elementIcon(element), null, Modifier.size(34.dp)); Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${rec.weapon} · ${rec.element}", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Text(if (mode == "radiant") "For Radiant monsters weak to ${rec.element}" else "For regular monsters weak to ${rec.element}", color = accent, fontSize = 13.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatChip("TOTAL DEF", "${rec.defense}", Modifier.weight(1f))
                    if (rec.visages.isNotEmpty()) {
                        StatChip("VISAGE", rec.pattern, Modifier.weight(1f))
                        StatChip("VISAGE COST", "${rec.visageCost}/12", Modifier.weight(1f))
                    }
                }
            }
        }
        buildItems(rec, accent)
    }
}

@Composable
fun CharactersTab(chars: List<Character>, crecs: List<CharRec>) {
    var selected by remember { mutableStateOf<String?>(null) }
    val sel = crecs.firstOrNull { it.name == selected }
    val ch = chars.firstOrNull { it.name == selected }
    if (sel == null || ch == null) CharacterList(chars, crecs) { selected = it }
    else { BackHandler { selected = null }; CharacterBuildDetail(ch, sel) { selected = null } }
}

@Composable
fun CharacterList(chars: List<Character>, crecs: List<CharRec>, onOpen: (String) -> Unit) {
    val named = remember { chars.filter { c -> crecs.any { it.name == c.name } }.sortedBy { if (it.rarity == "SSR") 0 else 1 } }
    var weapon by remember { mutableStateOf<String?>(null) }
    val weapons = remember { named.map { it.weapon }.distinct() }
    val shown = named.filter { weapon == null || it.weapon == weapon }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Characters", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Gold) }
        item { Text("Tap a character for a recommended build and buddy. Your own Fated Adventurer uses the Builds tab.", color = Color(0xFF8E8E98), fontSize = 12.sp) }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(weapons) { w -> Pill(w, Gold, weapon == w, WEAPON_ICONS[w]) { weapon = if (weapon == w) null else w } } } }
        items(shown, key = { it.name }) { c ->
            val rb = crecs.first { it.name == c.name }.buddies.firstOrNull()
            val col = ELEMENT_COLOR[c.element] ?: Color(0xFF8E8E98)
            Row(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(16.dp)).clickable { onOpen(c.name) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(64.dp).background(Color(0xFF0D0D10), RoundedCornerShape(12.dp)), Alignment.Center) {
                    AsyncImage(CDN + "img/" + c.image, c.name, Modifier.size(60.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(c.rarity, color = if (c.rarity == "SSR") Gold else Color(0xFF9C5CE0), fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                    Text("${c.weapon} · ${c.role}", color = Color(0xFFB8B8C0), fontSize = 12.sp)
                    Text(c.element, color = col, fontSize = 12.sp)
                    if (rb != null) Text("Buddy: ${rb.name} (${rb.tier})", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text("›", color = Gold, fontSize = 24.sp)
            }
        }
    }
}

@Composable
fun CharacterBuildDetail(c: Character, cr: CharRec, onBack: () -> Unit) {
    var mode by remember { mutableStateOf("radiant") }
    val rec = cr.recs.firstOrNull { it.mode == mode } ?: cr.recs.first()
    val accent = ELEMENT_COLOR[c.element] ?: Gold
    val m = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
    val d = c.details
    fun list(k: String): List<String> = d?.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { Text("‹ Back to characters", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onBack).padding(16.dp, 10.dp)) }
        item {
            Row(m.fillMaxWidth().background(Card, RoundedCornerShape(18.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(CDN + "img/" + c.image, c.name, Modifier.size(72.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(c.name, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text("${c.rarity} · ${c.weapon} · ${c.role}", color = Color(0xFFB8B8C0), fontSize = 13.sp)
                    Text(c.element, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { SectionTitle("RECOMMENDED BUDDY") }
        items(cr.buddies) { b ->
            val best = b === cr.buddies.first()
            Row(m.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(12.dp)) {
                Box(Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF0D0D10))) {
                    AsyncImage(CDN + "img/" + b.image, b.name, Modifier.requiredSize(76.dp).align(Alignment.BottomStart))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row { Text((if (best) "👍 " else "") + b.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = if (best) Gold else Color.White, fontSize = 15.sp)
                        Text("${b.tier} · ${b.type}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).height(8.dp).background(Color(0xFF33333A), RoundedCornerShape(4.dp))) {
                            Box(Modifier.fillMaxWidth(b.match / 100f).fillMaxHeight().background(Gold, RoundedCornerShape(4.dp)))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("${b.match}% match", color = Gold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                    Text(b.why, color = Gold, fontSize = 12.sp)
                    var more by remember { mutableStateOf(false) }
                    val short = b.note.substringBefore(". ").let { if (it.length < b.note.length) "$it." else it }
                    Text(if (more) b.note else short, color = Color(0xFFB8B8C0), fontSize = 13.sp)
                    if (short != b.note) Text(if (more) "Hide full description ▲" else "Full description ▼", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { more = !more })
                }
            }
        }
        item { SectionTitle("BUILD") }
        item { Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { ModePills(mode) { mode = it } } }
        item {
            Row(m.fillMaxWidth().background(Card, RoundedCornerShape(18.dp)).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip("TOTAL DEF", "${rec.defense}", Modifier.weight(1f))
                StatChip("VISAGE", rec.pattern, Modifier.weight(1f))
                StatChip("VISAGE COST", "${rec.visageCost}/12", Modifier.weight(1f))
            }
        }
        buildItems(rec, accent)
        if (d != null) {
            fun section(title: String, all: List<String>) {
                val lines = all.filter { it.isNotBlank() }
                if (lines.isEmpty()) return
                item { SectionTitle(title) }
                items(lines) { Text(it, color = Color(0xFFD8D8E0), fontSize = 14.sp, lineHeight = 20.sp, modifier = m.fillMaxWidth().background(Card, RoundedCornerShape(12.dp)).padding(12.dp)) }
            }
            section("QUICK REVIEW", list("review"))
            section("CORE PASSIVE", listOf(d.optString("passive")))
            section("HOW TO PLAY", list("tips"))
            section("BEST INSIGHTS", list("insights"))
            section("TEAM", listOf(d.optString("team")))
        }
    }
}

@Composable
fun DatabaseScreen(weapons: List<Weapon>, armors: List<Armor>, skills: SkillData, visages: VisageData, monsters: List<Monster>,
                   characters: List<Character>, buddies: List<Buddy>, armorSets: List<ArmorSet>) {
    var section by remember { mutableStateOf<String?>(null) }
    val entries = listOf(
        Triple("Weapons", "${weapons.size} weapons with attack, element and affinity", "⚔"),
        Triple("Armor", "${armors.size} pieces and ${armorSets.size} sets", "▣"),
        Triple("Skills", "${skills.skills.size} armor skills and ${skills.sets.size} set skills", "✦"),
        Triple("Visages", "${visages.visages.size} visages and ${visages.sets.size} Ink sets", "◈"),
        Triple("Monsters", "${monsters.size} large monsters, weaknesses and weak points", "☠"),
        Triple("Buddies", "${buddies.size} buddies ranked by tier", "✚"))
    val sec = section
    if (sec == null) {
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("Database", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Gold) }
            item { Text("Reference data for the game. Builds use this data behind the scenes.", color = Color(0xFF8E8E98), fontSize = 13.sp) }
            items(entries) { (name, desc, icon) ->
                Row(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(16.dp)).clickable { section = name }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(icon, fontSize = 26.sp, color = Gold, modifier = Modifier.width(40.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 17.sp)
                        Text(desc, color = Color(0xFF8E8E98), fontSize = 12.sp)
                    }
                    Text("›", color = Gold, fontSize = 24.sp)
                }
            }
        }
    } else {
        BackHandler { section = null }
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Text("‹ Database", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { section = null }.padding(16.dp, 10.dp, 16.dp, 0.dp))
            Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.statusBars)) {
                when (sec) {
                    "Weapons" -> WeaponsScreen(weapons)
                    "Armor" -> ArmorScreen(armors, armorSets)
                    "Skills" -> SkillsScreen(skills)
                    "Visages" -> VisagesScreen(visages)
                    "Monsters" -> MonstersScreen(monsters)
                    else -> BuddiesScreen(buddies)
                }
            }
        }
    }
}

private val HUE_TO_GOLD = androidx.compose.ui.graphics.ColorMatrix(floatArrayOf(-0.4129f, 0.5394f, 0.8735f, 0.0000f, 0.0000f, 0.4523f, 0.6662f, -0.1185f, 0.0000f, 0.0000f, -0.3095f, 1.7108f, -0.4013f, 0.0000f, 0.0000f, 0.0000f, 0.0000f, 0.0000f, 1.0000f, 0.0000f))
private val SEPIA_GOLD = androidx.compose.ui.graphics.ColorMatrix(floatArrayOf(
    0.45f, 0.88f, 0.22f, 0f, 0f,
    0.40f, 0.78f, 0.19f, 0f, 0f,
    0.20f, 0.40f, 0.10f, 0f, 0f,
    0f, 0f, 0f, 1f, 0f))

/** Shows the icon with a gold frame: gold icons are untouched, purple ones are hue-shifted, others are tinted gold. */
@Composable
fun GoldIcon(url: String, desc: String, size: androidx.compose.ui.unit.Dp) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var mode by remember(url) { mutableStateOf(0) }
    val req = remember(url) { coil.request.ImageRequest.Builder(ctx).data(url).allowHardware(false).build() }
    AsyncImage(model = req, contentDescription = desc, modifier = Modifier.size(size),
        colorFilter = when (mode) {
            1 -> androidx.compose.ui.graphics.ColorFilter.colorMatrix(HUE_TO_GOLD)
            2 -> androidx.compose.ui.graphics.ColorFilter.colorMatrix(SEPIA_GOLD)
            else -> null
        },
        onSuccess = { st ->
            val bmp = (st.result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
            if (bmp != null && bmp.width > 8 && bmp.height > 8) {
                var gold = 0; var purple = 0
                val hsv = FloatArray(3)
                listOf(0.10f to 0.25f, 0.10f to 0.5f, 0.10f to 0.75f, 0.90f to 0.25f, 0.90f to 0.5f, 0.90f to 0.75f).forEach { (fx, fy) ->
                    android.graphics.Color.colorToHSV(bmp.getPixel((bmp.width * fx).toInt(), (bmp.height * fy).toInt()), hsv)
                    if (hsv[0] in 30f..65f && hsv[1] > 0.2f) gold++
                    if (hsv[0] in 230f..340f && hsv[1] > 0.10f) purple++
                }
                mode = if (gold >= 3) 0 else if (purple >= 3) 1 else 2
            }
        })
}
