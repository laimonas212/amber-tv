package dev.amber.tv

import android.content.Intent
import android.content.Context
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme as Material3Theme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.composed
import kotlin.math.abs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.content.ContextCompat
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.Surface as TvSurface
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawBehind
import kotlinx.coroutines.flow.collectLatest
import coil.request.ImageRequest
import androidx.compose.animation.core.LinearEasing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private const val PREFS = "amber_tv_prefs"
private const val PROFILE_META_PREFS = "amber_tv_profiles"
private data class LocalProfile(val id: String, val name: String)
private fun saveProfiles(context: Context, profiles: List<LocalProfile>, activeId: String) {
    val array = org.json.JSONArray()
    profiles.forEach { array.put(JSONObject().put("id", it.id).put("name", it.name)) }
    context.getSharedPreferences(PROFILE_META_PREFS, 0).edit().putString("profiles", array.toString()).putString("active_profile", activeId).apply()
}
private fun readProfiles(context: Context): List<LocalProfile> {
    val meta = context.getSharedPreferences(PROFILE_META_PREFS, 0)
    meta.getString("profiles", null)?.let { raw ->
        runCatching { val a=org.json.JSONArray(raw); (0 until a.length()).map { i -> val o=a.getJSONObject(i); LocalProfile(o.getString("id"),o.getString("name")) } }.getOrNull()?.let { if(it.isNotEmpty()) return it }
    }
    val id="profile_1"
    val legacy=context.getSharedPreferences(PREFS,0)
    val target=context.getSharedPreferences("amber_tv_$id",0)
    if(target.all.isEmpty() && legacy.all.isNotEmpty()) {
        val e=target.edit()
        legacy.all.forEach { (k,v) -> when(v) {
            is String -> e.putString(k,v); is Boolean -> e.putBoolean(k,v); is Int -> e.putInt(k,v)
            is Long -> e.putLong(k,v); is Float -> e.putFloat(k,v)
            is Set<*> -> e.putStringSet(k,v.filterIsInstance<String>().toSet())
        } }
        e.apply()
    }
    val initial=listOf(LocalProfile(id,"Laimonas")); saveProfiles(context,initial,id); return initial
}
private const val KEY_DOCK = "dock_packages"
private const val KEY_MONO = "monochrome_icons"
private const val KEY_ICON_MODE = "icon_display_mode"
private const val KEY_ICON_NO_BG = "icon_no_adaptive_background"
// Built-in virtual icon pack: every app icon rendered without its background.
private const val BUILTIN_CLEAR_PACK = "amber.builtin.clear"
private const val KEY_FONT = "font_choice"
private const val KEY_WALLPAPER = "wallpaper_choice"
private const val KEY_WALLPAPER_ID = "wallpaper_choice_id"
private const val KEY_SHOW_APP_NAMES = "show_app_names"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_ACCENT = "theme_accent"
private const val KEY_WALLPAPER_CACHE = "remote_wallpaper_catalog"
private data class WallpaperItem(val id: String, val title: String, val category: String, val url: String, val thumbnail: String = url.replace("w=2400", "w=1200"), val credit: String = "Unsplash")

private const val WALLPAPER_CATALOG_URL = "https://amberweb.lt/amber-tv/wallpapers.json"

private val defaultWallpapers = emptyList<WallpaperItem>()

private fun remoteWallpaperId(prefs: android.content.SharedPreferences, id: String?) { if (!id.isNullOrBlank()) prefs.edit().putString(KEY_WALLPAPER_ID, id).apply() }

private fun resolveWallpaperAsset(rawPath: String, folder: String): String? {
    val value = rawPath.trim()
    if (value.isBlank()) return null
    return runCatching {
        if (value.startsWith("https://", ignoreCase = true) || value.startsWith("http://", ignoreCase = true)) {
            URL(value).toString()
        } else {
            val fileName = value.substringAfterLast("/")
            val path = when {
                value.startsWith("/amber-tv/") -> value
                value.startsWith("amber-tv/") -> "/$value"
                value.startsWith("/wallpapers/images/") -> "/amber-tv/wallpapers/$fileName"
                value.startsWith("/wallpapers/thumbnails/") -> "/amber-tv/thumbnails/$fileName"
                value.startsWith("/wallpapers/") -> "/amber-tv/wallpapers/$fileName"
                value.startsWith("/thumbnails/") -> "/amber-tv/thumbnails/$fileName"
                value.startsWith("wallpapers/") || value.startsWith("thumbnails/") -> "/amber-tv/$value"
                value.startsWith("/") -> value
                else -> "/amber-tv/$folder/$value"
            }
            URL("https://amberweb.lt$path").toString()
        }
    }.getOrNull()
}

private fun parseWallpaperCatalog(raw: String): List<WallpaperItem> {
    val items = JSONObject(raw).getJSONArray("wallpapers")
    return buildList {
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val resolvedUrl = resolveWallpaperAsset(item.optString("url"), "wallpapers")
            val resolvedThumbnail = resolveWallpaperAsset(item.optString("thumbnail", item.optString("url")), "thumbnails")
            if (resolvedUrl?.startsWith("https://") == true) add(WallpaperItem(
                id = item.optString("id", "remote-$i"),
                title = item.optString("title", "Wallpaper"),
                category = item.optString("category", "Featured"),
                url = resolvedUrl,
                thumbnail = resolvedThumbnail?.takeIf { it.startsWith("https://") } ?: resolvedUrl,
                credit = item.optString("credit", "")
            ))
        }
    }
}

private suspend fun fetchRemoteWallpapers(): List<WallpaperItem> = withContext(Dispatchers.IO) {
    runCatching {
        val connection = URL(WALLPAPER_CATALOG_URL).openConnection().apply {
            connectTimeout = 10000
            readTimeout = 12000
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("Pragma", "no-cache")
            setRequestProperty("User-Agent", "AmberTV/1.0")
        }
        val raw = connection.getInputStream().bufferedReader().use { it.readText() }
        parseWallpaperCatalog(raw).also { require(it.isNotEmpty()) { "Wallpaper catalog is empty" } }
    }.getOrDefault(emptyList())
}


private const val INTER_FONT_URL = "https://raw.githubusercontent.com/google/fonts/main/ofl/inter/Inter%5Bopsz%2Cwght%5D.ttf"

private suspend fun downloadInterFont(context: Context): android.graphics.Typeface? = withContext(Dispatchers.IO) {
    runCatching {
        val directory = java.io.File(context.filesDir, "fonts").apply { mkdirs() }
        val target = java.io.File(directory, "Inter.ttf")
        if (!target.exists() || target.length() < 1024L) {
            val temporary = java.io.File(directory, "Inter.ttf.part")
            val connection = URL(INTER_FONT_URL).openConnection().apply {
                connectTimeout = 8000
                readTimeout = 15000
                setRequestProperty("User-Agent", "AmberTV/1.0")
            }
            connection.getInputStream().use { input -> temporary.outputStream().use { output -> input.copyTo(output) } }
            require(temporary.length() > 1024L) { "Google Font download was incomplete" }
            if (target.exists()) target.delete()
            check(temporary.renameTo(target)) { "Could not cache Google Font" }
        }
        android.graphics.Typeface.createFromFile(target)
    }.getOrNull()
}


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Material3Theme { TvMaterialTheme { ProvideSmoothFocusScrolling { AmberHome() } } } }
    }
}

private fun openHomeSettings(context: Context) {
    val candidates = listOf(
        Intent("android.settings.HOME_SETTINGS"),
        Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"),
        Intent(Settings.ACTION_SETTINGS)
    )
    for (intent in candidates) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) { }
    }
}

private data class InstalledTvApp(val packageName: String, val activityName: String, val label: String, val icon: Drawable)
private fun currentIconPack(context: Context): String = BUILTIN_CLEAR_PACK

private fun appIconBitmap(context: Context, app: InstalledTvApp, removeAdaptiveBackground: Boolean, size: Int = 160): Bitmap {
    val clearPack = true // Amber Clear is the single supported icon style.
    val strip = removeAdaptiveBackground || clearPack
    val baseDrawable = app.icon
    // Draw from a private copy so background icon rendering never races with other screens sharing the Drawable.
    val drawable = baseDrawable.constantState?.newDrawable()?.mutate() ?: baseDrawable
    val sourceSize = size * 2
    fun render(d: Drawable): Bitmap {
        val bmp = Bitmap.createBitmap(sourceSize, sourceSize, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, sourceSize, sourceSize)
        d.draw(Canvas(bmp))
        return bmp
    }
    val foreground = (drawable as? AdaptiveIconDrawable)?.foreground
    var source = render(if (strip && foreground != null) foreground else drawable)
    if (!strip) return Bitmap.createScaledBitmap(source, size, size, true)
    val pixels = IntArray(sourceSize * sourceSize)
    source.getPixels(pixels, 0, sourceSize, 0, 0, sourceSize, sourceSize)
    // A few adaptive icons ship an empty foreground layer: fall back to the complete icon.
    if (foreground != null && pixels.none { (it ushr 24) > 12 }) {
        source = render(drawable)
        source.getPixels(pixels, 0, sourceSize, 0, 0, sourceSize, sourceSize)
    }
    // Legacy (non-adaptive) icons carry a flat background inside the bitmap itself: key it out.
    if (clearPack && foreground == null && stripFlatBackground(pixels, sourceSize, sourceSize)) {
        source.setPixels(pixels, 0, sourceSize, 0, 0, sourceSize, sourceSize)
    }
    var left=sourceSize; var top=sourceSize; var right=-1; var bottom=-1
    for (y in 0 until sourceSize) for (x in 0 until sourceSize) if ((pixels[y*sourceSize+x] ushr 24)>12) {
        if(x<left) left=x; if(x>right) right=x; if(y<top) top=y; if(y>bottom) bottom=y
    }
    if(right<left || bottom<top) return Bitmap.createScaledBitmap(source,size,size,true)
    val pad=(maxOf(right-left+1,bottom-top+1)*.07f).toInt()
    left=(left-pad).coerceAtLeast(0); top=(top-pad).coerceAtLeast(0)
    right=(right+pad).coerceAtMost(sourceSize-1); bottom=(bottom+pad).coerceAtMost(sourceSize-1)
    val cropped=Bitmap.createBitmap(source,left,top,right-left+1,bottom-top+1)
    val output=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888)
    val outCanvas=Canvas(output)
    val scale=(size*.82f)/maxOf(cropped.width,cropped.height)
    val width=(cropped.width*scale).toInt(); val height=(cropped.height*scale).toInt()
    val dest=android.graphics.Rect((size-width)/2,(size-height)/2,(size+width)/2,(size+height)/2)
    outCanvas.drawBitmap(cropped,null,dest,android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG))
    return output
}

/**
 * Removes the flat background of a legacy (non-adaptive) icon in place.
 * The background colour is sampled from a ring just inside the icon's opaque bounds, then flood-filled
 * from there, so the glyph in the middle survives. Returns false (pixels untouched) when the icon has no
 * clear flat background, or when removing it would erase the glyph as well, so the original icon is kept.
 */
private fun stripFlatBackground(px: IntArray, w: Int, h: Int): Boolean {
    var left = w; var top = h; var right = -1; var bottom = -1
    var opaque = 0
    for (y in 0 until h) for (x in 0 until w) if ((px[y * w + x] ushr 24) > 200) {
        opaque++
        if (x < left) left = x; if (x > right) right = x
        if (y < top) top = y; if (y > bottom) bottom = y
    }
    if (opaque < 64 || right - left < 8 || bottom - top < 8) return false
    val inset = (minOf(right - left, bottom - top) * 0.035f).toInt().coerceAtLeast(2)
    val l = left + inset; val r = right - inset; val t = top + inset; val b = bottom - inset
    if (r <= l || b <= t) return false
    val seeds = ArrayList<Int>()
    fun addSeed(x: Int, y: Int) { val i = y * w + x; if ((px[i] ushr 24) > 200) seeds.add(i) }
    var sx = l
    while (sx <= r) { addSeed(sx, t); addSeed(sx, b); sx += 3 }
    var sy = t
    while (sy <= b) { addSeed(l, sy); addSeed(r, sy); sy += 3 }
    if (seeds.size < 12) return false
    var sumR = 0L; var sumG = 0L; var sumB = 0L
    for (i in seeds) { sumR += (px[i] shr 16) and 0xFF; sumG += (px[i] shr 8) and 0xFF; sumB += px[i] and 0xFF }
    val mr = (sumR / seeds.size).toInt(); val mg = (sumG / seeds.size).toInt(); val mb = (sumB / seeds.size).toInt()
    fun dist(c: Int) = abs(((c shr 16) and 0xFF) - mr) + abs(((c shr 8) and 0xFF) - mg) + abs((c and 0xFF) - mb)
    if (seeds.count { dist(px[it]) < 60 } < seeds.size * 0.7f) return false // no single flat colour -> leave it alone
    val removed = BooleanArray(w * h)
    val queue = IntArray(w * h)
    var head = 0
    var tail = 0
    for (i in seeds) if (dist(px[i]) < 60 && !removed[i]) { removed[i] = true; queue[tail++] = i }
    fun tryAdd(j: Int) {
        if (!removed[j] && (px[j] ushr 24) > 40 && dist(px[j]) < 90) { removed[j] = true; queue[tail++] = j }
    }
    while (head < tail) {
        val i = queue[head++]
        val cx = i % w
        val cy = i / w
        if (cx > 0) tryAdd(i - 1)
        if (cx < w - 1) tryAdd(i + 1)
        if (cy > 0) tryAdd(i - w)
        if (cy < h - 1) tryAdd(i + w)
    }
    // Enclosed counters (inside letters such as "O") are not reachable from the edge: key out near-identical colours too.
    for (i in px.indices) if (!removed[i] && (px[i] ushr 24) > 40 && dist(px[i]) < 40) removed[i] = true
    var removedCount = 0
    for (i in px.indices) if (removed[i] && (px[i] ushr 24) > 40) removedCount++
    if (removedCount < opaque * 0.10f || opaque - removedCount < opaque * 0.015f) return false
    for (i in px.indices) if (removed[i]) px[i] = 0
    // Soften the edge where the background was cut away, so no hard halo is left around the glyph.
    for (y in 1 until h - 1) for (x in 1 until w - 1) {
        val i = y * w + x
        if (!removed[i] && (px[i] ushr 24) > 0 && (removed[i - 1] || removed[i + 1] || removed[i - w] || removed[i + w])) {
            px[i] = (((px[i] ushr 24) / 2) shl 24) or (px[i] and 0xFFFFFF)
        }
    }
    return true
}
// ---------------------------------------------------------------------------------------------
// Icon cache + async icon rendering: app icons are rendered off the main thread and cached, so the
// Home screen can draw its first frame without waiting for PackageManager / bitmap work.
// ---------------------------------------------------------------------------------------------
private val appIconCache = android.util.LruCache<String, ImageBitmap>(128)
private val EmptyIconBitmap: ImageBitmap by lazy { ImageBitmap(1, 1) }

private fun appIconKey(app: InstalledTvApp, removeBackground: Boolean, pack: String, size: Int) =
    "${app.packageName}|$removeBackground|$pack|$size"

private fun cachedAppIcon(context: Context, app: InstalledTvApp, removeBackground: Boolean, size: Int): ImageBitmap {
    val key = appIconKey(app, removeBackground, currentIconPack(context), size)
    appIconCache.get(key)?.let { return it }
    return appIconBitmap(context, app, removeBackground, size).asImageBitmap().also { appIconCache.put(key, it) }
}

@Composable
private fun rememberAppIcon(app: InstalledTvApp, removeBackground: Boolean, size: Int): ImageBitmap {
    val context = LocalContext.current
    val key = appIconKey(app, removeBackground, currentIconPack(context), size)
    val state = produceState(initialValue = appIconCache.get(key) ?: EmptyIconBitmap, key) {
        val hit = appIconCache.get(key)
        value = hit ?: withContext(Dispatchers.Default) { cachedAppIcon(context, app, removeBackground, size) }
    }
    return state.value
}

// ---------------------------------------------------------------------------------------------
// Liquid motion helpers
// ---------------------------------------------------------------------------------------------
/** Springy focus scale with a slight overshoot, so focus changes feel fluid instead of linear. */
private fun Modifier.liquidFocusScale(focusedScale: Float): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val animated by animateFloatAsState(
        targetValue = if (focused) focusedScale else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "liquid-focus-scale"
    )
    this.onFocusChanged { focused = it.hasFocus }.graphicsLayer { scaleX = animated; scaleY = animated }
}

@Composable
private fun LiquidSwitch(checked: Boolean) {
    val palette = LocalAmberPalette.current
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 320f),
        label = "liquid-switch"
    )
    Box(
        Modifier.width(58.dp).height(32.dp).clip(RoundedCornerShape(50))
            .background(lerp(palette.text.copy(alpha = .18f), palette.accent, progress.coerceIn(0f, 1f)))
    ) {
        Box(Modifier.padding(4.dp).offset(x = 26.dp * progress).size(24.dp).clip(CircleShape).background(Color.White))
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SettingsRailItem(label: String, glyph: String, selected: Boolean, onFocus: () -> Unit) {
    val palette = LocalAmberPalette.current
    TvSurface(
        onClick = {},
        modifier = Modifier.fillMaxWidth().height(60.dp).onFocusChanged { if (it.hasFocus) onFocus() }.liquidFocusScale(1.04f),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(20.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) palette.accent.copy(alpha = .16f) else Color.Transparent,
            focusedContainerColor = palette.focus
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(glyph, color = if (selected) palette.accent else palette.text.copy(alpha = .75f), fontSize = 20.sp)
            Text(label, color = palette.text, fontSize = 17.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SettingsGlassRow(title: String, value: String, hint: String, glyph: String, onClick: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    val palette = LocalAmberPalette.current
    TvSurface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(84.dp).liquidFocusScale(1.02f),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(24.dp)),
        colors = ClickableSurfaceDefaults.colors(containerColor = palette.text.copy(alpha = .07f), focusedContainerColor = palette.focus),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(palette.accent.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                Text(glyph, color = palette.accent, fontSize = 20.sp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = palette.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(hint, color = palette.mutedText, fontSize = 12.sp, maxLines = 1)
            }
            if (trailing != null) trailing() else Text(value, color = palette.text.copy(alpha = .9f), fontSize = 15.sp, maxLines = 1)
        }
    }
}

@Composable
private fun SettingsToggleRow(title: String, hint: String, glyph: String, checked: Boolean, onToggle: () -> Unit) {
    SettingsGlassRow(title, if (checked) "On" else "Off", hint, glyph, onClick = onToggle, trailing = { LiquidSwitch(checked) })
}

private enum class Screen { HOME, SETTINGS, WALLPAPERS, ALL_APPS, MANAGE_DOCK }
private data class AmberPalette(val surface: Color, val focus: Color, val accent: Color, val border: Color, val text: Color, val mutedText: Color)
private val LocalAmberPalette = androidx.compose.runtime.staticCompositionLocalOf { AmberPalette(Color(0xB31A242B), Color(0xB34C6578), Color(0xFF78B7FF), Color(0x55FFFFFF), Color.White, Color.White.copy(alpha = .58f)) }

private fun loadInstalledTvApps(pm: PackageManager): List<InstalledTvApp> {
    val resolved = listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER).flatMap { category ->
        val query = Intent(Intent.ACTION_MAIN).addCategory(category)
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(query, 0)
    }
    val apps = resolved.mapNotNull { info ->
        val a = info.activityInfo ?: return@mapNotNull null
        InstalledTvApp(a.packageName, a.name, info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: a.packageName, info.loadIcon(pm))
    }.filter { it.packageName != "dev.amber.tv" }.distinctBy { it.packageName }
    val preferred = listOf("com.stremio.one","com.netflix.ninja","com.disney.disneyplus","com.google.android.youtube.tv","com.apple.atve.androidtv.appletv","com.amazon.amazonvideo.livingroom","lt.lrt.epika","lt.go3.android.tv","com.wbd.stream","com.plexapp.android","lt.telia.tv","com.spotify.tv.android")
    return apps.sortedWith(compareBy<InstalledTvApp> { val i = preferred.indexOf(it.packageName); if (i < 0) Int.MAX_VALUE else i }.thenBy { it.label.lowercase() })
}


@Composable
private fun AmberHome() {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val meta = remember { context.getSharedPreferences(PROFILE_META_PREFS, 0) }
    var profiles by remember { mutableStateOf(readProfiles(context)) }
    var activeProfileId by remember { mutableStateOf(meta.getString("active_profile", profiles.first().id) ?: profiles.first().id) }
    var showProfiles by remember { mutableStateOf(false) }
    var renameProfile by remember { mutableStateOf<LocalProfile?>(null) }
    val activeProfile = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()
    val prefs = remember(activeProfileId) { context.getSharedPreferences("amber_tv_$activeProfileId", 0) }
    var themeMode by remember { mutableIntStateOf(prefs.getInt(KEY_THEME_MODE, 0).coerceIn(0, 1)) }
    var accentChoice by remember { mutableIntStateOf(prefs.getInt(KEY_ACCENT, 0).coerceIn(0, 10)) }
    val accentColors = listOf(Color(0xFF78B7FF),Color(0xFFB69CFF),Color(0xFF72D6C1),Color(0xFFFFB86B),Color(0xFFFF82A8),Color(0xFFD0D5DA),Color(0xFFFFA6C9),Color(0xFFFFD166),Color(0xFFFF9B85),Color(0xFFC5A3FF),Color(0xFFA8D98B))
    val glassSurface = if (themeMode == 1) Color(0xFFF1F3F5) else Color(0xFF17232C)
    val glassFocus = accentColors[accentChoice].copy(alpha = if (themeMode == 1) .22f else .30f)
    // App discovery + icon rendering run off the main thread; the splash stays up until the dock icons are ready.
    var apps by remember { mutableStateOf<List<InstalledTvApp>>(emptyList()) }
    var screen by remember { mutableStateOf(Screen.HOME) }
    var iconMode by remember { mutableIntStateOf(prefs.getInt(KEY_ICON_MODE, if (prefs.getBoolean(KEY_MONO, false)) 1 else 0).coerceIn(0, 2)) }
    val mono = iconMode != 0
    var removeIconBackground by remember { mutableStateOf(prefs.getBoolean(KEY_ICON_NO_BG, false)) }
    var fontChoice by remember { mutableIntStateOf(prefs.getInt(KEY_FONT, 0)) }
    var wallpaperItems by remember {
        mutableStateOf(runCatching { parseWallpaperCatalog(prefs.getString(KEY_WALLPAPER_CACHE, null).orEmpty()) }.getOrDefault(emptyList()))
    }
    var wallpaperChoice by remember {
        mutableIntStateOf(
            wallpaperItems.indexOfFirst { it.id == prefs.getString(KEY_WALLPAPER_ID, null) }
                .takeIf { it >= 0 } ?: prefs.getInt(KEY_WALLPAPER, 0).coerceAtLeast(0)
        )
    }
    var showAppNames by remember { mutableStateOf(prefs.getBoolean(KEY_SHOW_APP_NAMES, true)) }
    val dockBounceIntensity = 0.55f
    var homeLayout by remember { mutableIntStateOf(prefs.getInt("home_layout", 0).coerceIn(0, 1)) }
    var homeSide by remember { mutableIntStateOf(prefs.getInt("home_side", 0).coerceIn(0, 1)) }
    var homeContentMode by remember { mutableIntStateOf(prefs.getInt("home_content_mode", 1).coerceIn(0, 2)) }
    var homeIconPosition by remember { mutableIntStateOf(prefs.getInt("home_icon_position", 0).coerceIn(0, 1)) }
    var homeFontSize by remember { mutableIntStateOf(prefs.getInt("list_font_size", 44).coerceIn(24, 64)) }
    var homeIconSize by remember { mutableIntStateOf(prefs.getInt("list_icon_size", 32).coerceIn(20, 64)) }
    var dockWiggle by remember { mutableStateOf(false) }
    var dockActionPackage by remember { mutableStateOf<String?>(null) }
    var movingDockPackage by remember { mutableStateOf<String?>(null) }
    var showAddDockDialog by remember { mutableStateOf(false) }
    val dockListState = rememberLazyListState()
    val homeListState = rememberLazyListState()
    // Jelly "wobble" that is kicked on every focus move and settles with a low-damping spring.
    val dockLiquid = remember { Animatable(0f) }
    var lastDockFocusedIndex by remember { mutableIntStateOf(-1) }
    var dockFocusedIndex by remember { mutableIntStateOf(-1) }
    var dockScrollJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val homeScroller = remember(homeListState) { SmoothListScroller(homeListState, scope) }
    val dockScroller = remember(dockListState) { SmoothListScroller(dockListState, scope) }
    SideEffect {
        homeScroller.dampingRatio = 0.92f
        homeScroller.stiffness = 420f
        dockScroller.dampingRatio = 0.90f
        dockScroller.stiffness = 380f
    }
    var wakeRefreshTick by remember { mutableIntStateOf(0) }
    // Android TV's POWER button usually suspends the display without killing this process.
    // Listen for the screen waking so remote services refresh immediately instead of waiting for the next timer.
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: android.content.Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_ON) wakeRefreshTick++
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_SCREEN_ON),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    var dock by remember {
        mutableStateOf(prefs.getString(KEY_DOCK, null)?.split("|")?.filter(String::isNotBlank) ?: emptyList())
    }
    LaunchedEffect(context) {
        val loaded = withContext(Dispatchers.Default) {
            runCatching { loadInstalledTvApps(context.packageManager) }.getOrDefault(emptyList())
        }
        if (prefs.getString(KEY_DOCK, null) == null) dock = loaded.map { it.packageName }
        apps = loaded
        // Pre-render the dock icons in the background so the first Home frame already has them.
        val warmIds = dock.ifEmpty { loaded.map { it.packageName } }.take(14).toSet()
        val noBackground = removeIconBackground
        withContext(Dispatchers.Default) {
            loaded.filter { it.packageName in warmIds }.forEach { runCatching { cachedAppIcon(context, it, noBackground, 160) } }
        }
    }
    fun saveDock(value: List<String>) { dock = value; prefs.edit().putString(KEY_DOCK, value.joinToString("|")).apply() }
    fun moveDockItem(index: Int, delta: Int) { val target = index + delta; if (target in dock.indices) { val next = dock.toMutableList(); val item = next.removeAt(index); next.add(target, item); saveDock(next) } }
    fun launch(app: InstalledTvApp) {
        runCatching { context.startActivity(Intent(Intent.ACTION_MAIN).setClassName(app.packageName, app.activityName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    BackHandler(showAddDockDialog || dockActionPackage != null || movingDockPackage != null || screen != Screen.HOME || dockWiggle) {
        when { showAddDockDialog -> showAddDockDialog = false; dockActionPackage != null -> dockActionPackage = null; movingDockPackage != null -> movingDockPackage = null; dockWiggle -> dockWiggle = false; else -> screen = if (screen == Screen.MANAGE_DOCK) Screen.SETTINGS else Screen.HOME }
    }
    // The web catalog is the only wallpaper source. Keep its last successful copy as an offline cache.
    LaunchedEffect(wakeRefreshTick) {
        while (true) {
            val remote = fetchRemoteWallpapers()
            if (remote.isNotEmpty()) {
                wallpaperItems = remote
                wallpaperChoice = remote.indexOfFirst { it.id == prefs.getString(KEY_WALLPAPER_ID, null) }
                    .takeIf { it >= 0 } ?: prefs.getInt(KEY_WALLPAPER, 0).coerceIn(remote.indices)
                if (prefs.getString(KEY_WALLPAPER_ID, null).isNullOrBlank()) {
                    prefs.edit().putString(KEY_WALLPAPER_ID, remote[wallpaperChoice].id).apply()
                }
                prefs.edit().putString(KEY_WALLPAPER_CACHE, JSONObject().put("wallpapers", org.json.JSONArray().apply {
                    remote.forEach { item ->
                        put(JSONObject().put("id", item.id).put("title", item.title).put("category", item.category)
                            .put("url", item.url).put("thumbnail", item.thumbnail).put("credit", item.credit))
                    }
                }).toString()).apply()
            }
            delay(if (remote.isEmpty()) 2 * 60 * 1000L else 15 * 60 * 1000L)
        }
    }
    var googleTypeface by remember { mutableStateOf<android.graphics.Typeface?>(null) }
    LaunchedEffect(fontChoice) { if (fontChoice == 3 && googleTypeface == null) googleTypeface = downloadInterFont(context) }
    val font = when (fontChoice) { 1 -> FontFamily.Serif; 2 -> FontFamily.Monospace; 3 -> googleTypeface?.let { FontFamily(it) } ?: FontFamily.SansSerif; else -> FontFamily.SansSerif }

    CompositionLocalProvider(LocalAmberPalette provides AmberPalette(glassSurface, glassFocus, accentColors[accentChoice], if (themeMode == 1) Color(0xFF17232C).copy(alpha = .22f) else Color.White.copy(alpha = .28f), if (themeMode == 1) Color(0xFF17232C) else Color.White, if (themeMode == 1) Color(0xFF52616A) else Color.White.copy(alpha = .58f))) {
    Box(Modifier.fillMaxSize().background(if (themeMode == 1) Color(0xFFE9EDF0) else Color(0xFF080D12))) {
        wallpaperItems.getOrNull(wallpaperChoice)?.let { wallpaper ->
            HomeWallpaper(wallpaper.url)
        }
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                (fadeIn(tween(260, easing = FastOutSlowInEasing)) + scaleIn(initialScale = .94f, animationSpec = spring(dampingRatio = .72f, stiffness = 260f))) togetherWith
                    (fadeOut(tween(160)) + scaleOut(targetScale = 1.03f, animationSpec = tween(200, easing = FastOutSlowInEasing)))
            },
            label = "amber-screen-transition"
        ) { activeScreen ->
        when (activeScreen) {
            Screen.HOME -> {
                val homeApps = dock.mapNotNull { p -> apps.find { it.packageName == p } }
                if (homeLayout == 0) {
                    // ============================== DOCK (frosted glass, bottom) ==============================
                    Box(Modifier.fillMaxSize()) {
                        Row(Modifier.fillMaxWidth().padding(start = 72.dp, end = 76.dp, top = 24.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            HomeClock(font)
                            Row(Modifier.padding(horizontal = 4.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                ProfileHeaderButton { showProfiles = true }
                                HeaderButton(Icons.Default.Apps, "All apps") { screen = Screen.ALL_APPS }
                                HeaderButton(Icons.Default.Settings, "Launcher settings") { screen = Screen.SETTINGS }
                            }
                        }
                        val dockShape = RoundedCornerShape(36.dp)
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 74.dp, end = 74.dp, bottom = 40.dp).height(148.dp).clip(dockShape)) {
                            // Frosted-glass surface. The grain is generated once and cached, so scrolling never redraws it.
                            Box(
                                Modifier.fillMaxSize()
                                    .clip(dockShape)
                                    .background(
                                        LocalAmberPalette.current.surface.copy(alpha = 0.96f)
                                    )
                                    .border(1.dp, Color.White.copy(alpha = .10f), dockShape)
                            )
                            WithoutAutoBringIntoView {
                                LazyRow(
                                    state = dockListState,
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 6.dp)
                                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                        .drawWithContent {
                                            drawContent()
                                            drawRect(brush = Brush.horizontalGradient(0f to Color.Transparent, 0.10f to Color.White, 0.90f to Color.White, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                                        },
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(homeApps, key = { it.packageName }) { app ->
                                        val index = dock.indexOf(app.packageName)
                                        val lazyIndex = homeApps.indexOfFirst { it.packageName == app.packageName }
                                        AppDockItem(app, index, iconMode, removeIconBackground, font, dockWiggle, showAppNames,
                                            liquid = { dockLiquid.value }, listState = dockListState,
                                            isMoving = movingDockPackage == app.packageName,
                                            onLongPress = { dockActionPackage = app.packageName },
                                            onRemove = { saveDock(dock - app.packageName); dockActionPackage = null },
                                            onClick = { if (movingDockPackage == app.packageName) movingDockPackage = null else if (dockWiggle) dockWiggle = false else launch(app) },
                                            onFocused = {
                                                val movingRight = lastDockFocusedIndex < 0 || index > lastDockFocusedIndex
                                                lastDockFocusedIndex = index
                                                val bounce = dockBounceIntensity
                                                if (bounce > 0f) scope.launch {
                                                    val kick = (dockLiquid.value + (if (movingRight) .5f else -.5f) * bounce).coerceIn(-1.2f, 1.2f)
                                                    dockLiquid.snapTo(kick)
                                                    dockLiquid.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 170f))
                                                }
                                                dockScroller.follow(app.packageName, lazyIndex, 0.62f)
                                            },
                                            onMove = { delta -> moveDockItem(index, delta) }
                                        )
                                    }
                                    item(key = "dock_add_button") {
                                        Box(Modifier.onFocusChanged { if (it.hasFocus) dockScroller.follow("dock_add_button", homeApps.size, 0.62f) }) {
                                            AddDockButton { showAddDockDialog = true }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // ============================== LIST (big type, no panel) ==============================
                    Box(Modifier.fillMaxSize()) {
                        Column(Modifier.align(Alignment.TopEnd).padding(top = 26.dp, end = 76.dp), horizontalAlignment = Alignment.End) {
                            HomeClock(font, large = true, alignEnd = true)
                        }
                        val listAtLeft = homeSide == 0
                        WithoutAutoBringIntoView {
                            LazyColumn(
                                state = homeListState,
                                modifier = Modifier.align(if (listAtLeft) Alignment.TopStart else Alignment.TopEnd)
                                    .padding(start = if (listAtLeft) 96.dp else 0.dp, end = if (listAtLeft) 0.dp else 96.dp, top = 120.dp, bottom = 36.dp)
                                    .width(720.dp).fillMaxHeight()
                                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                    .drawWithContent {
                                        drawContent()
                                        drawRect(brush = Brush.verticalGradient(0f to Color.Transparent, .05f to Color.White, .70f to Color.White, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                                    },
                                contentPadding = PaddingValues(top = 56.dp, bottom = 120.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = if (listAtLeft) Alignment.Start else Alignment.End
                            ) {
                                items(homeApps, key = { it.packageName }) { app ->
                                    val index = dock.indexOf(app.packageName)
                                    val lazyIndex = homeApps.indexOfFirst { it.packageName == app.packageName }
                                    Box(Modifier.fillMaxWidth().graphicsLayer {
                                        // Liquid list: soft fisheye toward the middle + a velocity stretch while gliding.
                                        val info = homeListState.layoutInfo
                                        val self = info.visibleItemsInfo.firstOrNull { it.key == app.packageName }
                                        if (self != null) {
                                            val half = (info.viewportEndOffset - info.viewportStartOffset) / 2f
                                            val center = info.viewportStartOffset + half
                                            val n = if (half > 0f) ((self.offset + self.size / 2f - center) / half).coerceIn(-1f, 1f) else 0f
                                            val near = 1f - abs(n)
                                            val base = 0.94f + 0.06f * near * near
                                            val stretch = abs(homeScroller.stretch.floatValue) * dockBounceIntensity * 0.04f
                                            transformOrigin = TransformOrigin(if (listAtLeft) 0f else 1f, .5f)
                                            scaleY = base * (1f + stretch)
                                            scaleX = base * (1f - stretch * 0.6f)
                                        }
                                    }) {
                                        ListAppEntry(app, homeSide, homeContentMode, homeIconPosition, homeIconSize, homeFontSize, iconMode, removeIconBackground, font,
                                            wiggle = dockWiggle, isMoving = movingDockPackage == app.packageName,
                                            onClick = { if (movingDockPackage == app.packageName) movingDockPackage = null else launch(app) },
                                            onLongPress = { dockActionPackage = app.packageName },
                                            onMove = { delta -> moveDockItem(index, delta) },
                                            onFocused = { homeScroller.follow(app.packageName, lazyIndex, 0.34f) })
                                    }
                                }
                                item(key = "home_add_app") {
                                    ListAddEntry(homeSide, homeFontSize, onClick = { showAddDockDialog = true },
                                        onFocused = { homeScroller.follow("home_add_app", homeApps.size, 0.34f) })
                                }
                            }
                        }
                        Column(Modifier.align(Alignment.BottomEnd).padding(end = 70.dp, bottom = 40.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            HomeTextButton("Profiles", Icons.Default.AccountCircle) { showProfiles = true }
                            HomeTextButton("All apps", Icons.Default.Apps) { screen = Screen.ALL_APPS }
                            HomeTextButton("Settings", Icons.Default.Settings) { screen = Screen.SETTINGS }
                        }
                    }
                }
            }
            Screen.SETTINGS -> SettingsScreen(
                iconMode = iconMode,
                fontChoice = fontChoice,
                wallpaperChoice = wallpaperChoice,
                wallpaperCount = wallpaperItems.size,
                showAppNames = showAppNames,
                themeMode = themeMode,
                accentChoice = accentChoice,
                onTheme = { themeMode = it; prefs.edit().putInt(KEY_THEME_MODE, it).apply() },
                onAccent = { accentChoice = it; prefs.edit().putInt(KEY_ACCENT, it).apply() },
                onIconMode = { iconMode = it; prefs.edit().putInt(KEY_ICON_MODE, it).putBoolean(KEY_MONO, it != 0).apply() },
                onShowAppNames = { showAppNames = it; prefs.edit().putBoolean(KEY_SHOW_APP_NAMES, it).apply() },
                onFont = { fontChoice = it; prefs.edit().putInt(KEY_FONT, it).apply() },
                onWallpaper = { screen = Screen.WALLPAPERS },
                onHomeSettings = { openHomeSettings(context) },
                onAccessibility = { runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } },
                onSystem = { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } },
                homeLayout = homeLayout, onHomeLayout = { homeLayout = it; prefs.edit().putInt("home_layout", it).apply() },
                homeSide = homeSide, onHomeSide = { homeSide = it; prefs.edit().putInt("home_side", it).apply() },
                homeContentMode = homeContentMode, onHomeContentMode = { homeContentMode = it; prefs.edit().putInt("home_content_mode", it).apply() },
                homeIconPosition = homeIconPosition, onHomeIconPosition = { homeIconPosition = it; prefs.edit().putInt("home_icon_position", it).apply() },
                homeFontSize = homeFontSize, onHomeFontSize = { homeFontSize = it; prefs.edit().putInt("list_font_size", it).apply() },
                homeIconSize = homeIconSize, onHomeIconSize = { homeIconSize = it; prefs.edit().putInt("list_icon_size", it).apply() },
                onBack = { screen = Screen.HOME })
            Screen.WALLPAPERS -> if (wallpaperItems.isNotEmpty()) WallpaperLibraryScreen(wallpaperItems, wallpaperChoice.coerceIn(wallpaperItems.indices), dock.mapNotNull { p -> apps.find { it.packageName == p } }, mono, font, onSelect = { index ->
                    wallpaperChoice = index
                    remoteWallpaperId(prefs, wallpaperItems.getOrNull(index)?.id)
                    prefs.edit().putInt(KEY_WALLPAPER, index).commit()
                }, onBack = { screen = Screen.SETTINGS }) else {
                Box(Modifier.fillMaxSize().background(Color(0xE9121B22)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Wallpaper library is temporarily unavailable", color = Color.White, fontSize = 20.sp)
                        Text("Amber TV will retry automatically when the server is reachable.", color = Color.White.copy(alpha = .65f), fontSize = 14.sp)
                        HeaderButton(Icons.Default.ArrowBack, "Back") { screen = Screen.SETTINGS }
                    }
                }
            }
            Screen.ALL_APPS -> AppListScreen("All apps", apps, iconMode, removeIconBackground, font, { screen = Screen.HOME }, ::launch)
            Screen.MANAGE_DOCK -> ManageDockScreen(apps, dock, iconMode, removeIconBackground, font, { screen = Screen.SETTINGS },
                { app -> saveDock(if (app.packageName in dock) dock - app.packageName else dock + app.packageName) },
                { index, delta -> val target = index + delta; if (target in dock.indices) { val next = dock.toMutableList(); val item = next.removeAt(index); next.add(target, item); saveDock(next) } })
        }
        }
        if (dockActionPackage != null) {
            val selectedApp = apps.firstOrNull { it.packageName == dockActionPackage }
            if (selectedApp != null) DockActionDialog(selectedApp, onDismiss = { dockActionPackage = null },
                onMove = { movingDockPackage = selectedApp.packageName; dockActionPackage = null },
                onRemove = { saveDock(dock - selectedApp.packageName); dockActionPackage = null })
        }
        if (showProfiles) ProfilePickerDialog(profiles, activeProfileId,
            onSelect = { p -> activeProfileId=p.id; saveProfiles(context,profiles,p.id); showProfiles=false; activity?.recreate() },
            onAdd = { val id="profile_${System.currentTimeMillis()}"; val name=if(profiles.none { it.name=="Dukra" }) "Dukra" else "Profilis ${profiles.size+1}"; profiles=profiles+LocalProfile(id,name); saveProfiles(context,profiles,activeProfileId) },
            onDelete = { p -> if(profiles.size>1 && p.id!=activeProfileId) { profiles=profiles.filterNot { it.id==p.id }; context.getSharedPreferences("amber_tv_${p.id}",0).edit().clear().apply(); saveProfiles(context,profiles,activeProfileId) } },
            onRename = { renameProfile = it },
            onClose = { showProfiles=false })
        renameProfile?.let { profile -> ProfileRenameDialog(profile.name, onSave = { newName -> profiles=profiles.map { if(it.id==profile.id) it.copy(name=newName) else it }; saveProfiles(context,profiles,activeProfileId); renameProfile=null }, onClose = { renameProfile=null }) }
        if (showAddDockDialog) AddDockDialog(apps, dock, iconMode, removeIconBackground, font,
            onApply = { selected -> saveDock(selected.map { it.packageName }) }, onClose = { showAddDockDialog = false })
    }
    }
}


@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ProfileHeaderButton(onClick:()->Unit) {
    TvSurface(onClick,Modifier.size(48.dp).liquidFocusScale(1.12f),shape=ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors=ClickableSurfaceDefaults.colors(containerColor=Color(0x18FFFFFF),focusedContainerColor=LocalAmberPalette.current.focus),
        scale=ClickableSurfaceDefaults.scale(focusedScale=1f)) {
        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { Icon(Icons.Default.AccountCircle, "Profiles", tint=Color.White, modifier=Modifier.size(25.dp)) }
    }
}
@Composable
private fun ProfilePickerDialog(profiles:List<LocalProfile>,activeId:String,onSelect:(LocalProfile)->Unit,onAdd:()->Unit,onDelete:(LocalProfile)->Unit,onRename:(LocalProfile)->Unit,onClose:()->Unit) {
    Dialog(onDismissRequest=onClose) {
        Column(Modifier.width(560.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xF21A242C))
            .border(1.dp,Color(0x55FFFFFF),RoundedCornerShape(28.dp)).padding(24.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text("Who's watching?",color=Color.White,fontSize=25.sp,fontWeight=FontWeight.SemiBold)
            Text("Each profile keeps its own wallpaper, colours and Dock",color=Color.White.copy(alpha=.62f),fontSize=14.sp)
            profiles.forEach { p ->
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        TvSurface(onClick={onSelect(p)},modifier=Modifier.fillMaxWidth().height(64.dp),shape=ClickableSurfaceDefaults.shape(RoundedCornerShape(16.dp)),
                            colors=ClickableSurfaceDefaults.colors(containerColor=if(p.id==activeId) Color(0x553D7890) else Color(0x22FFFFFF),focusedContainerColor=LocalAmberPalette.current.focus)) {
                            Row(Modifier.fillMaxSize().padding(horizontal=18.dp),verticalAlignment=Alignment.CenterVertically) {
                                Text("●",color=LocalAmberPalette.current.accent,fontSize=20.sp)
                                Text(p.name,Modifier.padding(start=14.dp),color=Color.White,fontSize=18.sp)
                                Spacer(Modifier.weight(1f))
                                if(p.id==activeId) Text("ACTIVE",color=LocalAmberPalette.current.accent,fontSize=11.sp)
                            }
                        }
                    }
                    TvSurface(onClick={onRename(p)},modifier=Modifier.size(48.dp),shape=ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),colors=ClickableSurfaceDefaults.colors(containerColor=Color(0x22FFFFFF),focusedContainerColor=LocalAmberPalette.current.focus)) { Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { Text("✎",color=Color.White,fontSize=20.sp) } }
                    if(profiles.size>1 && p.id!=activeId) TvSurface(onClick={onDelete(p)},modifier=Modifier.size(48.dp),
                        shape=ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),colors=ClickableSurfaceDefaults.colors(containerColor=Color(0x22FFFFFF),focusedContainerColor=Color(0x66B94B55))) {
                        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { Text("−",color=Color.White,fontSize=23.sp) }
                    }
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                TvSurface(onClick=onAdd,modifier=Modifier.weight(1f).height(54.dp),shape=ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
                    colors=ClickableSurfaceDefaults.colors(containerColor=Color(0x223FFFFFF),focusedContainerColor=LocalAmberPalette.current.focus)) {
                    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { Text("+  Add profile",color=Color.White,fontSize=16.sp) }
                }
                TvSurface(onClick=onClose,modifier=Modifier.width(120.dp).height(54.dp),shape=ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
                    colors=ClickableSurfaceDefaults.colors(containerColor=Color(0x223FFFFFF),focusedContainerColor=LocalAmberPalette.current.focus)) {
                    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { Text("Close",color=Color.White,fontSize=16.sp) }
                }
            }
        }
    }
}

@Composable
private fun ProfileRenameDialog(currentName:String,onSave:(String)->Unit,onClose:()->Unit) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    Dialog(onDismissRequest=onClose) {
        Column(Modifier.width(460.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xF21A242C))
            .border(1.dp,Color(0x55FFFFFF),RoundedCornerShape(24.dp)).padding(24.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Text("Rename profile",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.SemiBold)
            OutlinedTextField(value=name,onValueChange={name=it},singleLine=true,label={Text("Profile name")})
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                TvSurface(onClick=onClose,modifier=Modifier.weight(1f).height(50.dp),shape=ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),colors=ClickableSurfaceDefaults.colors(containerColor=Color(0x22FFFFFF),focusedContainerColor=LocalAmberPalette.current.focus)) { Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { Text("Cancel",color=Color.White) } }
                TvSurface(onClick={ if(name.isNotBlank()) onSave(name.trim()) },modifier=Modifier.weight(1f).height(50.dp),shape=ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),colors=ClickableSurfaceDefaults.colors(containerColor=Color(0x553D7890),focusedContainerColor=LocalAmberPalette.current.focus)) { Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { Text("Save",color=Color.White) } }
            }
        }
    }
}

@Composable
private fun HeaderButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    TvSurface(onClick, Modifier.size(48.dp).liquidFocusScale(1.12f), shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color(0x18FFFFFF), focusedContainerColor = LocalAmberPalette.current.focus),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(25.dp)) }
    }
}

@Composable
private fun ScreenTitle(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        HeaderButton(Icons.Default.ArrowBack, "Back", onBack)
        Text(title, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun WallpaperLibraryScreen(
    wallpapers: List<WallpaperItem>, selectedIndex: Int, dockApps: List<InstalledTvApp>,
    mono: Boolean, font: FontFamily, onSelect: (Int) -> Unit, onBack: () -> Unit) {
    var category by remember { mutableStateOf("All") }
    var focusedIndex by remember { mutableIntStateOf(selectedIndex) }
    var previewIndex by remember { mutableIntStateOf(selectedIndex) }
    LaunchedEffect(focusedIndex) { delay(90); previewIndex = focusedIndex }
    LaunchedEffect(selectedIndex) { focusedIndex = selectedIndex; previewIndex = selectedIndex }
    val categories = listOf("All") + wallpapers.map { it.category }.distinct()
    val filtered = wallpapers.withIndex().filter { category == "All" || it.value.category == category }
    val wallpaperListState = rememberLazyListState()
    LaunchedEffect(selectedIndex, category, wallpapers.size) {
        val selectedPosition = filtered.indexOfFirst { it.index == selectedIndex }
        if (selectedPosition >= 0) wallpaperListState.animateScrollToItem(selectedPosition)
    }
    Row(Modifier.fillMaxSize().background(Color(0x99101820)).padding(start = 64.dp, end = 64.dp, top = 28.dp, bottom = 28.dp), horizontalArrangement = Arrangement.spacedBy(34.dp)) {
        Column(Modifier.weight(0.82f).fillMaxHeight()) {
            ScreenTitle("Background", onBack)
            Text("Choose a look for your Amber TV home screen", color = Color.White.copy(alpha = .62f), fontSize = 14.sp, modifier = Modifier.padding(start = 66.dp, top = 3.dp, bottom = 18.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                items(categories) { item ->
                    @OptIn(ExperimentalTvMaterial3Api::class)
                    TvSurface(onClick = { category = item }, shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
                        colors = ClickableSurfaceDefaults.colors(containerColor = if (category == item) LocalAmberPalette.current.focus else LocalAmberPalette.current.surface, focusedContainerColor = LocalAmberPalette.current.focus)) {
                        Text(item, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp))
                    }
                }
            }
            LazyColumn(state = wallpaperListState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(filtered, key = { it.value.id }) { indexed ->
                    val wallpaper = indexed.value
                    val selected = indexed.index == selectedIndex
                    @OptIn(ExperimentalTvMaterial3Api::class)
                    TvSurface(onClick = { focusedIndex = indexed.index; previewIndex = indexed.index; onSelect(indexed.index) }, modifier = Modifier.fillMaxWidth().height(58.dp).onFocusChanged { if (it.isFocused) focusedIndex = indexed.index },
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                        colors = ClickableSurfaceDefaults.colors(containerColor = if (selected) LocalAmberPalette.current.focus else LocalAmberPalette.current.surface, focusedContainerColor = LocalAmberPalette.current.focus),
                        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.015f)) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(wallpaper.thumbnail, wallpaper.title, Modifier.size(width = 58.dp, height = 38.dp).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
                            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(wallpaper.title, color = LocalAmberPalette.current.text, fontSize = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                                Text(wallpaper.category, color = LocalAmberPalette.current.mutedText, fontSize = 11.sp)
                            }
                            if (selected) Text("✓", color = LocalAmberPalette.current.accent, fontSize = 18.sp, modifier = Modifier.padding(end = 4.dp))
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1.18f).fillMaxHeight().padding(top = 68.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val wallpaper = wallpapers[previewIndex.coerceIn(wallpapers.indices)]
            Crossfade(targetState = wallpaper.id, animationSpec = tween(380), label = "wallpaper-preview") {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF202A31))) {
                    AsyncImage(wallpaper.thumbnail, wallpaper.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x22000000), Color.Transparent, Color(0x99000000)))))
                    Row(Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("9:41", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Light, fontFamily = font)
                        Text("ALL APPS     ⚙ SETTINGS", color = Color.White.copy(alpha = .9f), fontSize = 9.sp)
                    }
                    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth(.92f).padding(bottom = 18.dp).clip(RoundedCornerShape(17.dp))
                        .background(LocalAmberPalette.current.surface).border(1.dp, LocalAmberPalette.current.border, RoundedCornerShape(17.dp)).padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        val previewApps = dockApps.take(6)
                        if (previewApps.isEmpty()) Text("Your dock is empty", color = Color.White.copy(alpha = .7f), modifier = Modifier.padding(12.dp), fontSize = 11.sp)
                        else previewApps.forEach { app ->
                            Column(Modifier.weight(1f).padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val icon = remember(app.packageName) { app.icon.toBitmap(96, 96).asImageBitmap() }
                                Image(icon, app.label, Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)), contentScale = ContentScale.Fit,
                                    colorFilter = if (mono) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null)
                                Text(app.label, color = Color.White, fontSize = 8.sp, maxLines = 1, fontFamily = font)
                            }
                        }
                    }
                }
            }
            Text(wallpaper.title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
            Text("LIVE HOME SCREEN PREVIEW  ·  " + wallpaper.category.uppercase(), color = Color.White.copy(alpha = .56f), fontSize = 10.sp, letterSpacing = 1.2.sp)
            Text("Select a background on the left to apply it instantly", color = Color.White.copy(alpha = .78f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun SettingsScreen(
    iconMode: Int,
    fontChoice: Int,
    wallpaperChoice: Int,
    wallpaperCount: Int,
    showAppNames: Boolean,
    themeMode: Int,
    accentChoice: Int,
    onTheme: (Int) -> Unit,
    onAccent: (Int) -> Unit,
    onShowAppNames: (Boolean) -> Unit,
    onIconMode: (Int) -> Unit,
    onFont: (Int) -> Unit,
    onWallpaper: () -> Unit,
    onHomeSettings: () -> Unit,
    onAccessibility: () -> Unit,
    onSystem: () -> Unit,
    homeLayout: Int,
    onHomeLayout: (Int) -> Unit,
    homeSide: Int,
    onHomeSide: (Int) -> Unit,
    homeContentMode: Int,
    onHomeContentMode: (Int) -> Unit,
    homeIconPosition: Int,
    onHomeIconPosition: (Int) -> Unit,
    homeFontSize: Int,
    onHomeFontSize: (Int) -> Unit,
    homeIconSize: Int,
    onHomeIconSize: (Int) -> Unit,
    onBack: () -> Unit
) {
    var choiceDialog by remember { mutableStateOf<SettingsChoice?>(null) }
    var category by remember { mutableIntStateOf(0) }
    val palette = LocalAmberPalette.current
    val categories = listOf("Appearance" to "✦", "Home screen" to "⌂", "Dock & icons" to "◈", "Wallpaper" to "▧", "System" to "⚙")
    val iconModes = listOf("Full colour", "Monochrome", "Mono · colour on focus")
    val fonts = listOf("System", "Serif", "Monospace", "Inter · Google Fonts")
    val accents = listOf("Ice blue", "Lavender", "Mint", "Amber", "Rose", "Neutral", "Pink", "Soft yellow", "Peach", "Lilac", "Sage")
    val paneShape = RoundedCornerShape(24.dp)
    Row(Modifier.fillMaxSize().padding(start = 76.dp, end = 76.dp, top = 30.dp, bottom = 30.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(Modifier.width(290.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ScreenTitle("Settings", onBack)
            Text("Simple settings, no extra effects", color = palette.mutedText, fontSize = 13.sp, modifier = Modifier.padding(start = 66.dp, bottom = 12.dp))
            categories.forEachIndexed { index, entry -> SettingsRailItem(entry.first, entry.second, selected = category == index, onFocus = { category = index }) }
        }
        Box(Modifier.weight(1f).fillMaxHeight().clip(paneShape).background(palette.surface).border(1.dp, palette.border.copy(alpha = .35f), paneShape)) {
            AnimatedContent(targetState = category, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "settings-pane") { current ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (current) {
                        0 -> {
                            item { SettingsGlassRow("Theme", if (themeMode == 0) "Dark" else "Light", "Dark or light appearance", "◐", onClick = { choiceDialog = SettingsChoice("Theme", listOf("Dark", "Light"), themeMode, onTheme) }) }
                            item { SettingsGlassRow("Accent colour", accents[accentChoice.coerceIn(accents.indices)], "Focus and highlight colour", "✦", onClick = { choiceDialog = SettingsChoice("Accent colour", accents, accentChoice, onAccent) }) }
                            item { SettingsGlassRow("Typography", fonts[fontChoice.coerceIn(fonts.indices)], "System fonts or optional Inter from Google Fonts", "Aa", onClick = { choiceDialog = SettingsChoice("Typography", fonts, fontChoice.coerceIn(fonts.indices), onFont) }) }
                        }
                        1 -> {
                            item { SettingsGlassRow("Layout", if (homeLayout == 0) "Dock" else "List", "Switch between the Dock and List home layouts", "▤", onClick = { choiceDialog = SettingsChoice("Home layout", listOf("Dock", "List"), homeLayout, onHomeLayout) }) }
                            if (homeLayout == 1) {
                                item { SettingsGlassRow("Position", if (homeSide == 0) "Left" else "Right", "Place the app list on either side", "↔", onClick = { choiceDialog = SettingsChoice("Home position", listOf("Left", "Right"), homeSide, onHomeSide) }) }
                                item { SettingsGlassRow("Content", listOf("Icons only", "Icons and text", "Text only")[homeContentMode], "Choose what each app entry displays", "◈", onClick = { choiceDialog = SettingsChoice("Home content", listOf("Icons only", "Icons and text", "Text only"), homeContentMode, onHomeContentMode) }) }
                                item { SettingsGlassRow("Icon position", if (homeIconPosition == 0) "Left / Top" else "Right / Bottom", "Icon placement relative to the label", "⇄", onClick = { choiceDialog = SettingsChoice("Home icon position", listOf("Left / Top", "Right / Bottom"), homeIconPosition, onHomeIconPosition) }) }
                                item { SettingsGlassRow("Font size", "$homeFontSize sp", "App label size", "Aa", onClick = { val values = listOf(24,28,32,36,40,44,48,56,64); choiceDialog = SettingsChoice("Home font size", values.map { "$it sp" }, values.indexOf(homeFontSize).coerceAtLeast(0)) { onHomeFontSize(values[it]) } }) }
                                item { SettingsGlassRow("Icon size", "$homeIconSize dp", "App icon dimensions", "▣", onClick = { val values = listOf(20,24,28,32,36,42,48,56,64); choiceDialog = SettingsChoice("Home icon size", values.map { "$it dp" }, values.indexOf(homeIconSize).coerceAtLeast(0)) { onHomeIconSize(values[it]) } }) }
                            }
                        }
                        2 -> {
                            item { SettingsGlassRow("Icon style", "Amber Clear", "Built-in icons with transparent backgrounds", "◈", onClick = {}) }
                            item { SettingsGlassRow("Colour", iconModes[iconMode.coerceIn(iconModes.indices)], "Full colour or monochrome app icons", "◉", onClick = { choiceDialog = SettingsChoice("Icon colour", iconModes, iconMode, onIconMode) }) }
                            item { SettingsToggleRow("App names", "Show names below Dock icons", "Aa", showAppNames) { onShowAppNames(!showAppNames) } }
                        }
                        3 -> item { SettingsGlassRow("Online wallpapers", if (wallpaperCount > 0) "${(wallpaperChoice + 1).coerceAtMost(wallpaperCount)} of $wallpaperCount" else "Unavailable", "One still image · cached on this device", "▧", onClick = onWallpaper) }
                        else -> {
                            item { SettingsGlassRow("Default Home app", "Android settings", "Choose which launcher opens with the Home button", "⌂", onClick = onHomeSettings) }
                            item { SettingsGlassRow("Home button helper", "Accessibility settings", "Enable the Amber TV Home button service", "⌘", onClick = onAccessibility) }
                            item { SettingsGlassRow("Device settings", "Android settings", "Network, display and system", "⚙", onClick = onSystem) }
                        }
                    }
                }
            }
        }
    }
    choiceDialog?.let { choice -> SettingsChoiceDialog(choice.title, choice.options, choice.selected, onSelect = { choice.onSelect(it); choiceDialog = null }, onClose = { choiceDialog = null }) }
}

private data class SettingsChoice(val title: String, val options: List<String>, val selected: Int, val onSelect: (Int) -> Unit)

@Composable
private fun SettingsChoiceDialog(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.width(560.dp).heightIn(max = 620.dp).clip(RoundedCornerShape(26.dp))
            .background(Color(0xF21A242C)).border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(26.dp))
            .padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
            Text("Choose an option", color = Color.White.copy(alpha = .62f), fontSize = 14.sp)
            val accentSwatches = listOf(Color(0xFF78B7FF),Color(0xFFB69CFF),Color(0xFF72D6C1),Color(0xFFFFB86B),Color(0xFFFF82A8),Color(0xFFD0D5DA),Color(0xFFFFA6C9),Color(0xFFFFD166),Color(0xFFFF9B85),Color(0xFFC5A3FF),Color(0xFFA8D98B))
            val surfaceSwatches = listOf(Color(0xFF17232C),Color(0xFF101820),Color(0xFF25212F),Color(0xFF202A24),Color(0xFF282828),Color(0xFF352432),Color(0xFF382F1D),Color(0xFF3A2925),Color(0xFF29233A),Color(0xFF263329))
            val swatches = when (title) { "Accent colour" -> accentSwatches; "Glass tint" -> surfaceSwatches; else -> emptyList() }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(options.size) { index ->
                    val active = index == selected
                    TvSurface(onClick = { onSelect(index) }, modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(13.dp)),
                        colors = ClickableSurfaceDefaults.colors(containerColor = if (active) Color(0x553D7890) else Color(0x22FFFFFF), focusedContainerColor = LocalAmberPalette.current.focus)) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (index < swatches.size) Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(swatches[index]).border(1.dp, Color.White.copy(alpha = .28f), RoundedCornerShape(7.dp)))
                            Text(options[index], Modifier.padding(start = if (index < swatches.size) 13.dp else 0.dp), color = Color.White, fontSize = 16.sp)
                            Spacer(Modifier.weight(1f))
                            if (active) Text("✓  SELECTED", color = LocalAmberPalette.current.accent, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun SettingsTile(title: String, value: String, hint: String, glyph: String, onClick: () -> Unit) {
    val palette = LocalAmberPalette.current
    @OptIn(ExperimentalTvMaterial3Api::class)
    TvSurface(onClick, Modifier.fillMaxWidth().height(142.dp), shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(22.dp)),
        colors = ClickableSurfaceDefaults.colors(containerColor = palette.surface, focusedContainerColor = palette.focus),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.025f)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 15.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(glyph, color = palette.text.copy(alpha = .9f), fontSize = 25.sp, fontWeight = FontWeight.Light)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = palette.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(value, color = palette.text.copy(alpha = .88f), fontSize = 14.sp)
                Text(hint, color = palette.mutedText.copy(alpha = .9f), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, value: String, hint: String, onClick: () -> Unit) {
    @OptIn(ExperimentalTvMaterial3Api::class)
    TvSurface(onClick, Modifier.fillMaxWidth().height(76.dp), shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(16.dp)),
        colors = ClickableSurfaceDefaults.colors(containerColor = LocalAmberPalette.current.surface, focusedContainerColor = LocalAmberPalette.current.focus),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.015f)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold); Text(hint, color = Color(0xFFB7C2C9), fontSize = 12.sp) }
            Text(value, color = Color.White, fontSize = 16.sp)
        }
    }
}

@Composable
private fun HomeClock(font: FontFamily, large: Boolean = false, alignEnd: Boolean = false) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(60_000L - (now.second * 1000L + now.nano / 1_000_000L) + 30L)
        }
    }
    Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(now.format(DateTimeFormatter.ofPattern("H:mm")), color = if (LocalAmberPalette.current.text == Color.White) Color.White else Color(0xFF17232C), fontSize = if (large) 44.sp else 36.sp, fontWeight = if (large) FontWeight.Medium else FontWeight.Light, fontFamily = font)
    }
}

@Composable
private fun HomeWallpaper(url: String) {
    val context = LocalContext.current
    val request = remember(url) {
        ImageRequest.Builder(context).data(url)
            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
            .diskCachePolicy(coil.request.CachePolicy.ENABLED)
            .crossfade(220).build()
    }
    AsyncImage(model = request, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ListAppEntry(
    app: InstalledTvApp, side: Int, contentMode: Int, iconPosition: Int, iconSize: Int, fontSize: Int,
    iconMode: Int, removeIconBackground: Boolean, font: FontFamily, wiggle: Boolean, isMoving: Boolean,
    onClick: () -> Unit, onLongPress: () -> Unit, onMove: (Int) -> Unit, onFocused: () -> Unit
) {
    val bitmap = rememberAppIcon(app, removeIconBackground, 160)
    var focused by remember { mutableStateOf(false) }
    val focusScale by animateFloatAsState(if (focused) 1.04f else 1f, animationSpec = spring(dampingRatio = .78f, stiffness = 420f), label = "list-focus-scale")
    val glow by animateFloatAsState(if (focused || isMoving) 1f else 0f, animationSpec = tween(170), label = "list-focus-glow")
    val textAlpha by animateFloatAsState(if (focused || isMoving) 1f else .78f, animationSpec = tween(170), label = "list-text-alpha")
    val accent = LocalAmberPalette.current.accent
    val keyScope = rememberCoroutineScope()
    var longPressJob by remember { mutableStateOf<Job?>(null) }
    var longPressTriggered by remember { mutableStateOf(false) }
    var suppressNextOkKeyUp by remember { mutableStateOf(false) }
    val showIcon = contentMode != 2
    val showText = contentMode != 0
    val shape = RoundedCornerShape(28.dp)
    val rowHeight = maxOf(fontSize * 1.9f, iconSize + 26f).dp
    TvSurface(
        onClick = {
            // OK is handled in onPreviewKeyEvent so a held OK can open the Move/Remove bubble.
        },
        modifier = Modifier.fillMaxWidth().height(rowHeight)
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() }
            .graphicsLayer {
                scaleX = focusScale; scaleY = focusScale
                transformOrigin = TransformOrigin(if (side == 0) 0f else 1f, .5f)
            }
            .drawBehind {
                drawRoundRect(Color.White.copy(alpha = .13f * glow), cornerRadius = androidx.compose.ui.geometry.CornerRadius(28.dp.toPx()))
            }
            .then(if (isMoving) Modifier.border(1.5.dp, accent, shape) else Modifier)
            .onPreviewKeyEvent { event ->
                val isOkKey = event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter
                if (isOkKey && event.type == KeyEventType.KeyUp && suppressNextOkKeyUp) {
                    suppressNextOkKeyUp = false
                    true
                } else if (isMoving && event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                    onMove(-1); true
                } else if (isMoving && event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                    onMove(1); true
                } else if (isMoving && event.type == KeyEventType.KeyDown && isOkKey) {
                    suppressNextOkKeyUp = true
                    onClick()
                    true
                } else if (!isMoving && !wiggle && isOkKey && event.type == KeyEventType.KeyDown) {
                    if (longPressJob == null && !longPressTriggered) {
                        longPressJob = keyScope.launch {
                            delay(650)
                            longPressTriggered = true
                            longPressJob = null
                        }
                    }
                    true
                } else if (!isMoving && !wiggle && isOkKey && event.type == KeyEventType.KeyUp) {
                    longPressJob?.cancel()
                    longPressJob = null
                    if (longPressTriggered) {
                        longPressTriggered = false
                        onLongPress()
                    } else {
                        onClick()
                    }
                    true
                } else false
            },
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color.Transparent),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (side == 0) Arrangement.Start else Arrangement.End
        ) {
            val iconContent = @Composable {
                if (showIcon) Image(
                    bitmap, app.label,
                    Modifier.size(iconSize.dp).clip(RoundedCornerShape(iconSize.dp * .22f)),
                    contentScale = ContentScale.Fit,
                    colorFilter = if (iconMode == 1 || (iconMode == 2 && !focused))
                        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
                )
            }
            val titleContent = @Composable {
                if (showText) Text(
                    app.label, color = Color.White.copy(alpha = textAlpha), fontSize = fontSize.sp,
                    fontWeight = FontWeight.Medium, letterSpacing = (-0.5).sp, fontFamily = font, maxLines = 1
                )
            }
            if (iconPosition == 0) {
                iconContent(); if (showIcon && showText) Spacer(Modifier.width((iconSize * .45f).dp)); titleContent()
            } else {
                titleContent(); if (showIcon && showText) Spacer(Modifier.width((iconSize * .45f).dp)); iconContent()
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ListAddEntry(side: Int, fontSize: Int, onClick: () -> Unit, onFocused: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    TvSurface(
        onClick,
        Modifier.fillMaxWidth().height((fontSize * 1.5f).dp)
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() }
            .liquidFocusScale(1.03f),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(24.dp)),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color(0x22FFFFFF)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (side == 0) Arrangement.Start else Arrangement.End
        ) {
            Text("+", color = Color.White.copy(alpha = if (focused) .95f else .5f), fontSize = (fontSize * .7f).sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.width(14.dp))
            Text("Add app", color = Color.White.copy(alpha = if (focused) .95f else .5f), fontSize = (fontSize * .5f).sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HomeTextButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val tint = Color.White.copy(alpha = if (focused) 1f else .78f)
    TvSurface(
        onClick,
        Modifier.onFocusChanged { focused = it.isFocused }.liquidFocusScale(1.06f),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color(0x26FFFFFF)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Row(
            Modifier.border(1.dp, if (focused) Color(0x66FFFFFF) else Color.Transparent, RoundedCornerShape(50)).padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(label, color = tint, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Icon(icon, label, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HomeAppEntry(
    app: InstalledTvApp, layout: Int, contentMode: Int, iconPosition: Int,
    iconSize: Int, fontSize: Int, iconMode: Int, removeIconBackground: Boolean,
    font: FontFamily, onClick: () -> Unit, onFocused: () -> Unit,
    onLongPress: () -> Unit, onMove: (Int) -> Unit
) {
    val bitmap = rememberAppIcon(app, removeIconBackground, 160)
    var focused by remember { mutableStateOf(false) }
    val focusScale by animateFloatAsState(if (focused) 1.045f else 1f, animationSpec = spring(dampingRatio = .72f, stiffness = 320f), label = "home-app-focus-zoom")
    val showIcon = contentMode != 2
    val showText = contentMode != 0
    val rowStyle = layout == 1
    val shape = RoundedCornerShape(if (rowStyle) 18.dp else 24.dp)
    TvSurface(
        onClick,
        modifier = (if (rowStyle) Modifier.fillMaxWidth().height((iconSize + 28).coerceAtLeast(66).dp) else Modifier.fillMaxWidth().height(100.dp))
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() }
            .graphicsLayer {
                scaleX = focusScale; scaleY = focusScale
            },
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = Color(0x3AFFFFFF)
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        val icon = @Composable {
            if (showIcon) Image(
                bitmap, app.label,
                Modifier.size(iconSize.dp).clip(RoundedCornerShape(15.dp)),
                contentScale = ContentScale.Fit,
                colorFilter = if (iconMode == 1 || (iconMode == 2 && !focused))
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
            )
        }
        val title = @Composable {
            if (showText) Text(app.label, color = Color.White.copy(alpha = .96f),
                fontSize = fontSize.sp, fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium,
                fontFamily = font, maxLines = 1)
        }
        if (!rowStyle) {
            Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                if (iconPosition == 0) { icon(); if (showIcon && showText) Spacer(Modifier.height(7.dp)); title() }
                else { title(); if (showIcon && showText) Spacer(Modifier.height(7.dp)); icon() }
            }
        } else {
            Row(Modifier.fillMaxSize().padding(horizontal = 17.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (iconPosition == 0) { icon(); title() } else { Spacer(Modifier.weight(1f)); title(); icon() }
                if (iconPosition == 0) Spacer(Modifier.weight(1f))
                if (!showIcon && !showText) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AppListScreen(title: String, apps: List<InstalledTvApp>, iconMode: Int, removeIconBackground: Boolean, font: FontFamily, onBack: () -> Unit, onLaunch: (InstalledTvApp) -> Unit) {
    Column(Modifier.fillMaxSize().padding(start = 76.dp, end = 76.dp, top = 34.dp, bottom = 26.dp)) {
        ScreenTitle(title, onBack); Spacer(Modifier.height(20.dp))
        LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 150.dp), modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            gridItems(apps, key = { it.packageName }) { app -> AppTile(app, iconMode, removeIconBackground, font) { onLaunch(app) } }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun AppTile(app: InstalledTvApp, iconMode: Int, removeIconBackground: Boolean, font: FontFamily, onClick: () -> Unit) {
    val context = LocalContext.current
    val bitmap = rememberAppIcon(app, removeIconBackground, 160)
    var focused by remember { mutableStateOf(false) }
    TvSurface(onClick, Modifier.height(150.dp).fillMaxWidth().onFocusChanged { focused = it.isFocused }.liquidFocusScale(1.05f), shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(22.dp)),
        colors = ClickableSurfaceDefaults.colors(containerColor = LocalAmberPalette.current.surface, focusedContainerColor = LocalAmberPalette.current.focus),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)) {
        Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Image(bitmap, app.label, Modifier.size(70.dp).clip(RoundedCornerShape(if (removeIconBackground) 17.dp else 17.dp)), contentScale = ContentScale.Fit,
                colorFilter = if (iconMode == 1 || (iconMode == 2 && !focused)) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null)
            Spacer(Modifier.height(10.dp))
            Text(app.label, color = LocalAmberPalette.current.text, fontSize = 15.sp, fontFamily = font, maxLines = 1)
        }
    }
}

@Composable
private fun ManageDockScreen(apps: List<InstalledTvApp>, dock: List<String>, iconMode: Int, removeIconBackground: Boolean, font: FontFamily, onBack: () -> Unit, onToggle: (InstalledTvApp) -> Unit, onMove: (Int, Int) -> Unit) {
    val selected = dock.mapNotNull { p -> apps.find { it.packageName == p } }
    val remaining = apps.filter { it.packageName !in dock }
    Column(Modifier.fillMaxSize().padding(start = 76.dp, end = 76.dp, top = 26.dp, bottom = 20.dp)) {
        ScreenTitle("Manage Dock", onBack)
        Text("DOCK ORDER  ·  Use arrows to move apps", color = Color(0xFFD0D9DE), fontSize = 12.sp, letterSpacing = 1.5.sp)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(selected, key = { it.packageName }) { app ->
                val index = dock.indexOf(app.packageName)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.weight(1f)) { AppListRow(app, iconMode, removeIconBackground, font) {} }
                    SmallAction("↑", index > 0) { onMove(index, -1) }
                    SmallAction("↓", index < dock.lastIndex) { onMove(index, 1) }
                    SmallAction("−", true) { onToggle(app) }
                }
            }
            item { Text("ADD APPS", color = Color(0xFFD0D9DE), fontSize = 12.sp, letterSpacing = 1.5.sp) }
            items(remaining, key = { "add_" + it.packageName }) { app ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { AppListRow(app, iconMode, removeIconBackground, font) {} }
                    SmallAction("+", true) { onToggle(app) }
                }
            }
        }
    }
}

@Composable
private fun AppListRow(app: InstalledTvApp, iconMode: Int, removeIconBackground: Boolean, font: FontFamily, onClick: () -> Unit) {
    val context = LocalContext.current
    val bitmap = rememberAppIcon(app, removeIconBackground, 96)
    var focused by remember { mutableStateOf(false) }
    @OptIn(ExperimentalTvMaterial3Api::class)
    TvSurface(onClick, Modifier.fillMaxWidth().height(58.dp).onFocusChanged { focused = it.isFocused }, shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(13.dp)),
        colors = ClickableSurfaceDefaults.colors(containerColor = LocalAmberPalette.current.surface, focusedContainerColor = LocalAmberPalette.current.focus)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(bitmap, app.label, Modifier.size(34.dp).clip(RoundedCornerShape(if (removeIconBackground) 8.dp else 0.dp)), colorFilter = if (iconMode == 1 || (iconMode == 2 && !focused)) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null)
            Spacer(Modifier.width(16.dp)); Text(app.label, color = Color.White, fontSize = 16.sp, fontFamily = font)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SmallAction(label: String, enabled: Boolean, onClick: () -> Unit) {
    TvSurface(onClick, Modifier.size(48.dp), enabled = enabled, shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color(0xAA18232C), focusedContainerColor = Color(0xDD435563))) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(label, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
    }
}


@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun AddDockButton(onClick: () -> Unit) {
    TvSurface(onClick, Modifier.size(76.dp), shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(22.dp)),
        colors = ClickableSurfaceDefaults.colors(containerColor = LocalAmberPalette.current.surface, focusedContainerColor = LocalAmberPalette.current.focus),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("+", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Light)
        }
    }
}

@Composable
private fun DockActionDialog(app: InstalledTvApp, onDismiss: () -> Unit, onMove: () -> Unit, onRemove: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Row(
            Modifier.width(330.dp).clip(RoundedCornerShape(28.dp))
                .background(LocalAmberPalette.current.surface)
                .border(1.dp, LocalAmberPalette.current.border, RoundedCornerShape(28.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockGlassAction("↔", "Move", onMove)
            DockGlassAction("−", "Remove", onRemove)
            DockGlassAction("×", "Cancel", onDismiss)
        }
    }
}

@Composable
private fun DockGlassAction(symbol: String, title: String, onClick: () -> Unit) {
    @OptIn(ExperimentalTvMaterial3Api::class)
    TvSurface(
        onClick,
        Modifier.width(96.dp).height(68.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(19.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color(0x33FFFFFF),
            focusedContainerColor = Color(0x55FFFFFF)
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f)
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(symbol, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
            Text(title, color = Color.White.copy(alpha = .9f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }    }
}

@Composable
private fun AddDockDialog(
    apps: List<InstalledTvApp>,
    dockPackages: List<String>,
    iconMode: Int,
    removeIconBackground: Boolean,
    font: FontFamily,
    onApply: (List<InstalledTvApp>) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(dockPackages.toSet()) }
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.width(760.dp).height(500.dp).clip(RoundedCornerShape(30.dp))
                .background(LocalAmberPalette.current.surface)
                .border(1.dp, LocalAmberPalette.current.border, RoundedCornerShape(30.dp))
                .padding(24.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Dock apps", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                    Text("${selected.size} selected", color = Color.White.copy(alpha = .58f), fontSize = 13.sp)
                }
                DockGlassAction("✓", "Done", { onApply(apps.filter { it.packageName in selected }); onClose() })
            }
            Spacer(Modifier.height(18.dp))
            if (apps.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No apps available", color = Color.White.copy(alpha = .65f), fontSize = 17.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    gridItems(apps, key = { it.packageName }) { app ->
                        val isSelected = app.packageName in selected
                        val bitmap = rememberAppIcon(app, removeIconBackground, 120)
                        @OptIn(ExperimentalTvMaterial3Api::class)
                        TvSurface(
                            onClick = { selected = if (isSelected) selected - app.packageName else selected + app.packageName },
                            modifier = Modifier.height(116.dp),
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(16.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = Color.Transparent,
                                focusedContainerColor = Color(0x20FFFFFF)
                            ),
                            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.035f)
                        ) {
                            Box(Modifier.fillMaxSize().padding(7.dp)) {
                                Image(
                                    bitmap, app.label,
                                    Modifier.align(Alignment.Center).padding(bottom = 17.dp).size(62.dp),
                                    contentScale = ContentScale.Fit,
                                    colorFilter = if (iconMode == 1) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
                                )
                                Text(
                                    app.label,
                                    Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                                    color = Color.White.copy(alpha = .88f),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.SansSerif,
                                    maxLines = 1
                                )
                                Box(
                                    Modifier.align(Alignment.TopEnd).size(19.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (isSelected) Color.White else Color(0x33000000))
                                        .then(if (isSelected) Modifier else Modifier.border(1.dp, Color(0x99FFFFFF), RoundedCornerShape(50))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) Text("✓", color = Color(0xFF202329), fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.SansSerif)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun AppDockItem(app: InstalledTvApp, itemIndex: Int, iconMode: Int, removeIconBackground: Boolean, font: FontFamily, wiggle: Boolean, showAppNames: Boolean, isMoving: Boolean, onLongPress: () -> Unit, onRemove: () -> Unit, onClick: () -> Unit, onFocused: () -> Unit, onMove: (Int) -> Unit, liquid: () -> Float, listState: LazyListState) {
    val context = LocalContext.current
    val bitmap = rememberAppIcon(app, removeIconBackground, 160)
    var focused by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(focused, isMoving, itemIndex) {
        if (focused) bringIntoViewRequester.bringIntoView()
    }
    val keyScope = rememberCoroutineScope()
    var longPressJob by remember { mutableStateOf<Job?>(null) }
    var longPressTriggered by remember { mutableStateOf(false) }
    var suppressNextOkKeyUp by remember { mutableStateOf(false) }
    Box(
        Modifier.width(132.dp).height(108.dp).graphicsLayer {
            // Liquid dock: a fisheye lift toward the centre of the visible row plus a squash-and-stretch wobble.
            val info = listState.layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { it.key == app.packageName }
            val l = liquid()
            if (item != null) {
                val half = (info.viewportEndOffset - info.viewportStartOffset) / 2f
                val center = info.viewportStartOffset + half
                val n = if (half > 0f) ((item.offset + item.size / 2f - center) / half).coerceIn(-1f, 1f) else 0f
                val near = 1f - abs(n)
                val lift = near * near
                val base = 1f + 0.05f * lift
                scaleX = base * (1f + 0.07f * abs(l))
                scaleY = base * (1f - 0.04f * abs(l))
                translationY = -4.dp.toPx() * lift
                translationX = l * 16.dp.toPx() * (1f - 0.55f * abs(n))
            }
        },
        contentAlignment = Alignment.TopEnd
    ) {
        TvSurface({
            // OK is handled entirely in onPreviewKeyEvent to avoid a second click on key release.
        }, Modifier.fillMaxSize().bringIntoViewRequester(bringIntoViewRequester).onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() }
            .liquidFocusScale(1.06f)
            .graphicsLayer { if (isMoving) { scaleX = 1.045f; scaleY = 1.045f } }
            .onPreviewKeyEvent { event ->
                val isOkKey = event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter
                if (isOkKey && event.type == KeyEventType.KeyUp && suppressNextOkKeyUp) {
                    // Move mode ends on KeyDown; consume its matching KeyUp so it cannot launch the app.
                    suppressNextOkKeyUp = false
                    true
                } else if (isMoving && event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
                    onMove(-1); true
                } else if (isMoving && event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight) {
                    onMove(1); true
                } else if (isMoving && event.type == KeyEventType.KeyDown && isOkKey) {
                    suppressNextOkKeyUp = true
                    onClick()
                    true
                } else if (!isMoving && !wiggle && isOkKey && event.type == KeyEventType.KeyDown) {
                    if (longPressJob == null && !longPressTriggered) {
                        longPressJob = keyScope.launch {
                            delay(650)
                            longPressTriggered = true
                            longPressJob = null
                        }
                    }
                    true
                } else if (!isMoving && !wiggle && isOkKey && event.type == KeyEventType.KeyUp) {
                    longPressJob?.cancel()
                    longPressJob = null
                    if (longPressTriggered) {
                        // Open the action bubble only after the hold is released, so this OK KeyUp
                        // cannot activate the first focused action inside the newly opened dialog.
                        longPressTriggered = false
                        onLongPress()
                    } else {
                        onClick()
                    }
                    true
                } else false
            },
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(27.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                focusedContainerColor = if (isMoving) Color.Transparent else Color(0x32FFFFFF)
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)) {
            Column(Modifier.fillMaxSize().padding(horizontal = 11.dp, vertical = if (showAppNames) 10.dp else 7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Image(bitmap, app.label, Modifier.size(if (showAppNames) 52.dp else 76.dp).clip(RoundedCornerShape(if (removeIconBackground) 18.dp else if (showAppNames) 13.dp else 19.dp)), contentScale = ContentScale.Fit,
                    colorFilter = if (iconMode == 1 || (iconMode == 2 && !focused)) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null)
                if (showAppNames) {
                    Spacer(Modifier.height(6.dp))
                    Text(app.label, color = Color.White.copy(alpha = .96f), fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, fontFamily = font)
                }
            }
        }
        if (isMoving) {
            Row(Modifier.fillMaxWidth().align(Alignment.Center), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("‹", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)
                Text("›", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)
            }
        }
        if (wiggle) {
            TvSurface(onRemove, Modifier.padding(top = 2.dp, end = 2.dp).size(27.dp), shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
                colors = ClickableSurfaceDefaults.colors(containerColor = Color(0xFFE34D4D), focusedContainerColor = Color(0xFFFF7777))) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("−", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}