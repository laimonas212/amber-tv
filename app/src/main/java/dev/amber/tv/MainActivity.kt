package dev.amber.tv

import android.content.Intent
import android.content.Context
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Xml
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.googlefonts.Font as DownloadableGoogleFont
import androidx.compose.ui.text.googlefonts.GoogleFont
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
import java.io.StringReader
import java.io.File
import java.util.zip.ZipFile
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
private const val KEY_ICON_PACK = "icon_pack_package"
// Built-in virtual icon pack: every app icon rendered without its background.
private const val BUILTIN_CLEAR_PACK = "amber.builtin.clear"
private const val BUILTIN_WHICONS_PACK = "amber.builtin.whicons"
private const val WHICONS_ARCHIVE_NAME = "Whicons-Private-Icons.zip"
private const val KEY_FONT = "font_choice"

private val googleFontNames = listOf(
    "Roboto", "Open Sans", "Montserrat", "Poppins", "Inter",
    "Lato", "Nunito", "Playfair Display", "Oswald", "Manrope", "DM Sans", "Outfit"
)

private val googleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private fun fontFamilyForChoice(choice: Int): FontFamily = when (choice) {
    0 -> FontFamily.SansSerif
    1 -> FontFamily.Serif
    2 -> FontFamily.Monospace
    else -> {
        val googleFont = GoogleFont(googleFontNames.getOrElse(choice - 3) { googleFontNames.first() })
        FontFamily(
            DownloadableGoogleFont(googleFont = googleFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
            DownloadableGoogleFont(googleFont = googleFont, fontProvider = googleFontProvider, weight = FontWeight.Medium),
            DownloadableGoogleFont(googleFont = googleFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
            DownloadableGoogleFont(googleFont = googleFont, fontProvider = googleFontProvider, weight = FontWeight.Bold)
        )
    }
}
private const val KEY_WALLPAPER = "wallpaper_choice"
private const val KEY_WALLPAPER_ID = "wallpaper_choice_id"
private const val KEY_WEATHER = "show_weather"
private const val KEY_SHOW_APP_NAMES = "show_app_names"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_ACCENT = "theme_accent"
private const val KEY_SURFACE = "theme_surface"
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


class MainActivity : ComponentActivity() {
    private val ambientIdleHandler = Handler(Looper.getMainLooper())
    private val ambientIdleStart = Runnable {
        if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
            runCatching { startActivity(Intent(this, AmberAmbientActivity::class.java)) }
        }
    }

    private fun resetAmbientIdleTimer() {
        ambientIdleHandler.removeCallbacks(ambientIdleStart)
        val meta = getSharedPreferences("amber_tv_profiles", MODE_PRIVATE)
        val profileId = meta.getString("active_profile", "profile_1") ?: "profile_1"
        val prefs = getSharedPreferences("amber_tv_$profileId", MODE_PRIVATE)
        val delayMinutes = prefs.getInt("ambient_start_delay_minutes", 5)
        if (delayMinutes > 0 && lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
            ambientIdleHandler.postDelayed(ambientIdleStart, delayMinutes * 60_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Material3Theme { TvMaterialTheme { ProvideSmoothFocusScrolling { AmberHome() } } } }
    }

    override fun onResume() {
        super.onResume()
        resetAmbientIdleTimer()
    }

    override fun onPause() {
        ambientIdleHandler.removeCallbacks(ambientIdleStart)
        super.onPause()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        resetAmbientIdleTimer()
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
private data class InstalledIconPack(val packageName: String, val label: String)

private fun loadInstalledIconPacks(pm: PackageManager): List<InstalledIconPack> {
    val actions = listOf(
        "org.adw.ActivityStarter.THEMES",
        "org.adw.launcher.THEMES",
        "com.anddoes.launcher.THEME",
        "com.novalauncher.THEME",
        "com.teslacoilsw.launcher.THEME"
    )
    return actions.flatMap { action ->
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(Intent(action), PackageManager.GET_META_DATA)
    }.mapNotNull { info ->
        val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
        runCatching {
            val res = pm.getResourcesForApplication(pkg)
            val xmlId = res.getIdentifier("appfilter", "xml", pkg)
            if (xmlId != 0) {
                res.openRawResource(xmlId).use { }
            } else {
                res.assets.open("appfilter.xml").use { }
            }
            InstalledIconPack(pkg, info.loadLabel(pm)?.toString() ?: pkg)
        }.getOrNull()
    }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
}

private fun currentIconPack(context: Context): String {
    val active = context.getSharedPreferences(PROFILE_META_PREFS, 0).getString("active_profile", "profile_1") ?: "profile_1"
    return context.getSharedPreferences("amber_tv_$active", 0).getString(KEY_ICON_PACK, "") ?: ""
}

private fun whiconsArchiveFile(context: Context): File? =
    context.getExternalFilesDir(null)?.let { File(it, WHICONS_ARCHIVE_NAME) }

private fun hasWhiconsArchive(context: Context): Boolean =
    whiconsArchiveFile(context)?.isFile == true

private data class LocalWhiconsIndex(
    val archivePath: String,
    val archiveLength: Long,
    val modifiedAt: Long,
    val zip: ZipFile,
    val componentToFile: Map<String, String>
)

private object LocalWhiconsPack {
    @Volatile private var cached: LocalWhiconsIndex? = null

    @Synchronized
    fun open(context: Context): LocalWhiconsIndex? {
        val file = whiconsArchiveFile(context)?.takeIf { it.isFile } ?: return null
        cached?.let {
            if (it.archivePath == file.absolutePath &&
                it.archiveLength == file.length() &&
                it.modifiedAt == file.lastModified()
            ) return it
        }

        val zip = runCatching { ZipFile(file) }.getOrNull() ?: return null
        val indexEntry = zip.getEntry("index.json")
        if (indexEntry == null) {
            zip.close()
            return null
        }

        val componentToFile = runCatching {
            val raw = zip.getInputStream(indexEntry).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val index = JSONObject(raw)
            val components = index.optJSONObject("component_map") ?: JSONObject()
            val icons = index.optJSONObject("icons") ?: JSONObject()
            val iconFiles = HashMap<String, String>(icons.length())
            for (i in 0 until icons.length()) {
                val name = icons.names()?.optString(i).orEmpty()
                val path = icons.optJSONObject(name)?.optString("file").orEmpty()
                if (name.isNotBlank() && path.startsWith("icons/") && path.endsWith(".webp")) {
                    iconFiles[name] = path
                }
            }

            val mapped = HashMap<String, String>(components.length())
            for (i in 0 until components.length()) {
                val component = components.names()?.optString(i).orEmpty()
                val drawable = components.optString(component).orEmpty()
                val path = iconFiles[drawable]
                if (component.isNotBlank() && path != null) mapped[component] = path
            }
            mapped
        }.getOrElse {
            zip.close()
            return null
        }

        if (componentToFile.isEmpty()) {
            zip.close()
            return null
        }

        cached?.zip?.let { runCatching { it.close() } }
        return LocalWhiconsIndex(
            archivePath = file.absolutePath,
            archiveLength = file.length(),
            modifiedAt = file.lastModified(),
            zip = zip,
            componentToFile = componentToFile
        ).also { cached = it }
    }

    fun iconBitmap(context: Context, app: InstalledTvApp, size: Int): Bitmap? {
        val index = open(context) ?: return null
        val activity = app.activityName
        val fullActivity = if (activity.startsWith(".")) app.packageName + activity else activity
        val exactKeys = listOf(
            "${app.packageName}/$activity",
            "${app.packageName}/$fullActivity"
        ).distinct()
        var path = exactKeys.firstNotNullOfOrNull { index.componentToFile[it] }

        if (path == null) {
            val simpleActivity = activity.substringAfterLast(".")
            path = index.componentToFile.entries.firstOrNull {
                it.key.startsWith(app.packageName + "/") &&
                    (it.key.endsWith("/$activity") || it.key.endsWith("/$fullActivity") || it.key.endsWith("/$simpleActivity"))
            }?.value
        }
        if (path == null) {
            path = index.componentToFile.entries.firstOrNull { it.key.startsWith(app.packageName + "/") }?.value
        }
        val entry = path?.let { index.zip.getEntry(it) } ?: return null
        val decoded = runCatching {
            index.zip.getInputStream(entry).use { input ->
                BitmapFactory.decodeStream(input)
            }
        }.getOrNull() ?: return null
        return if (decoded.width == size && decoded.height == size) decoded
        else Bitmap.createScaledBitmap(decoded, size, size, true)
    }
}

private fun readIconPackEntries(pm: PackageManager, packageName: String): List<Pair<String, String>> {
    val res = pm.getResourcesForApplication(packageName)
    val xml = runCatching {
        val xmlId = res.getIdentifier("appfilter", "xml", packageName)
        if (xmlId != 0) {
            res.openRawResource(xmlId).bufferedReader().use { it.readText() }
        } else {
            res.assets.open("appfilter.xml").bufferedReader().use { it.readText() }
        }
    }.getOrElse { return emptyList() }

    val parser = Xml.newPullParser()
    parser.setInput(StringReader(xml))
    val entries = ArrayList<Pair<String, String>>()
    var event = parser.eventType
    while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
        if (event == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name.equals("item", ignoreCase = true)) {
            val component = parser.getAttributeValue(null, "component")
            val drawable = parser.getAttributeValue(null, "drawable")
            if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                val normalized = component.substringAfter("ComponentInfo{", component).substringBefore("}").trim()
                entries.add(normalized to drawable)
            }
        }
        event = parser.next()
    }
    return entries
}

private fun themedAppIcon(context: Context, app: InstalledTvApp): Drawable? {
    val pack = currentIconPack(context).takeIf { it.isNotBlank() && it != BUILTIN_CLEAR_PACK && it != BUILTIN_WHICONS_PACK } ?: return null
    return runCatching {
        val pm = context.packageManager
        val res = pm.getResourcesForApplication(pack)
        val entries = iconPackEntries.getOrPut(pack) { readIconPackEntries(pm, pack) }
        val exact = app.packageName + "/" + app.activityName
        val simpleActivity = app.activityName.substringAfterLast(".")
        val name = entries.firstOrNull { it.first == exact || it.first == "/" + app.activityName }?.second
            ?: entries.firstOrNull { it.first.startsWith(app.packageName + "/") }?.second
            ?: entries.firstOrNull { it.first.endsWith("/$simpleActivity") }?.second
            ?: return@runCatching null
        val id = res.getIdentifier(name, "drawable", pack).takeIf { it != 0 } ?: res.getIdentifier(name, "mipmap", pack)
        if (id == 0) null else res.getDrawable(id, null)
    }.getOrNull()
}
private fun appIconBitmap(context: Context, app: InstalledTvApp, removeAdaptiveBackground: Boolean, size: Int = 160): Bitmap {
    val selectedPack = currentIconPack(context)
    if (selectedPack == BUILTIN_WHICONS_PACK) {
        LocalWhiconsPack.iconBitmap(context, app, size)?.let { return it }
    }
    val clearPack = selectedPack == BUILTIN_CLEAR_PACK
    val strip = removeAdaptiveBackground || clearPack
    val baseDrawable = themedAppIcon(context, app) ?: app.icon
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
private val iconPackEntries = java.util.concurrent.ConcurrentHashMap<String, List<Pair<String, String>>>()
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

private enum class Screen { HOME, WEATHER, SETTINGS, WALLPAPERS, AMBIENT, LAUNCHER, ALL_APPS, MANAGE_DOCK }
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
        // Some TV/system packages expose broken labels or icons; one bad result must not
        // prevent the launcher from displaying every other installed app.
        val label = runCatching { info.loadLabel(pm)?.toString() }
            .getOrNull()?.takeIf { it.isNotBlank() } ?: a.packageName
        val icon = runCatching { info.loadIcon(pm) }.getOrElse { pm.defaultActivityIcon }
        InstalledTvApp(a.packageName, a.name, label, icon)
    }.filter { it.packageName != "dev.amber.tv" }.distinctBy { it.packageName }
    val preferred = listOf("com.stremio.one","com.netflix.ninja","com.disney.disneyplus","com.google.android.youtube.tv","com.apple.atve.androidtv.appletv","com.amazon.amazonvideo.livingroom","lt.lrt.epika","lt.go3.android.tv","com.wbd.stream","com.plexapp.android","lt.telia.tv","com.spotify.tv.android")
    return apps.sortedWith(compareBy<InstalledTvApp> { val i = preferred.indexOf(it.packageName); if (i < 0) Int.MAX_VALUE else i }.thenBy { it.label.lowercase() })
}

private data class WeatherInfo(val temperature: Int, val code: Int)
private data class WeatherCity(val name:String,val latitude:Double,val longitude:Double,val timezone:String="auto")
private data class WeatherHour(val time:String,val temperature:Int,val code:Int,val rain:Int)
private data class WeatherDay(val date:String,val min:Int,val max:Int,val code:Int,val rain:Int,val sunrise:String,val sunset:String)
private data class WeatherStationData(val current:WeatherInfo,val apparent:Int,val humidity:Int,val wind:Int,val windDirection:Int,val uv:Double,val hours:List<WeatherHour>,val days:List<WeatherDay>)
private val defaultWeatherCity=WeatherCity("Vilnius",54.6872,25.2797,"Europe/Vilnius")
private const val KEY_WEATHER_CITIES="weather_cities"
private const val KEY_WEATHER_BACKGROUND="weather_background"
private fun loadWeatherCities(p:android.content.SharedPreferences):List<WeatherCity> {
 val raw=p.getString(KEY_WEATHER_CITIES,null) ?: return listOf(defaultWeatherCity)
 return runCatching { val a=org.json.JSONArray(raw);(0 until a.length()).map { i->val o=a.getJSONObject(i);WeatherCity(o.getString("name"),o.getDouble("latitude"),o.getDouble("longitude"),o.optString("timezone","auto")) }.ifEmpty { listOf(defaultWeatherCity) } }.getOrDefault(listOf(defaultWeatherCity))
}
private fun saveWeatherCities(p:android.content.SharedPreferences,c:List<WeatherCity>) { val a=org.json.JSONArray();c.forEach { a.put(JSONObject().put("name",it.name).put("latitude",it.latitude).put("longitude",it.longitude).put("timezone",it.timezone)) };p.edit().putString(KEY_WEATHER_CITIES,a.toString()).apply() }
private fun weatherDescription(code:Int)=when(code){0->"Clear sky";1->"Mainly clear";2->"Partly cloudy";3->"Overcast";45,48->"Fog";in 51..57->"Drizzle";in 61..67->"Rain";in 71..77->"Snowfall";in 80..82->"Rain showers";in 85..86->"Snow showers";in 95..99->"Thunderstorm";else->"Weather conditions"}
private fun weatherGlyph(code:Int)=when(code){0->"☀";1,2->"⛅";3->"☁";45,48->"≋";in 51..67->"🌧";in 71..86->"❄";in 95..99->"⛈";else->"☁"}
private suspend fun geocodeWeatherCities(query:String):List<WeatherCity> = withContext(Dispatchers.IO) {
 runCatching {
  val q=java.net.URLEncoder.encode(query,"UTF-8")
  val url=URL("https://geocoding-api.open-meteo.com/v1/search?name="+q+"&count=12&language=en&format=json")
  val json=JSONObject(url.openConnection().apply { connectTimeout=7000;readTimeout=8000 }.getInputStream().bufferedReader().use { it.readText() })
  val results=json.optJSONArray("results") ?: return@runCatching emptyList()
  (0 until results.length()).map { i ->
   val o=results.getJSONObject(i)
   val name=o.optString("name")
   val region=o.optString("admin1")
   WeatherCity(if(region.isNotBlank() && !name.equals(region,true)) "$name, $region" else name,
    o.getDouble("latitude"),o.getDouble("longitude"),o.optString("timezone","auto"))
  }.distinctBy { it.name.lowercase() }
 }.getOrDefault(emptyList())
}

private suspend fun fetchWeatherStation(city:WeatherCity):WeatherStationData?=withContext(Dispatchers.IO){ runCatching {
 val tz=java.net.URLEncoder.encode(city.timezone,"UTF-8")
 val url="https://api.open-meteo.com/v1/forecast?latitude="+city.latitude+"&longitude="+city.longitude+"&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,wind_direction_10m&hourly=temperature_2m,precipitation_probability,weather_code,uv_index&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_probability_max&forecast_days=16&timezone="+tz
 val conn=URL(url).openConnection().apply{connectTimeout=8000;readTimeout=10000;setRequestProperty("User-Agent","AmberTV/1.0")}
 val j=JSONObject(conn.getInputStream().bufferedReader().use{it.readText()});val c=j.getJSONObject("current");val h=j.getJSONObject("hourly");val d=j.getJSONObject("daily");val times=h.getJSONArray("time");val currentTime=c.optString("time");var start=0
 for(i in 0 until times.length())if(times.getString(i)>=currentTime){start=i;break}
 val hours=(start until minOf(start+24,times.length())).map{i->WeatherHour(times.getString(i),h.getJSONArray("temperature_2m").getDouble(i).toInt(),h.getJSONArray("weather_code").getInt(i),h.getJSONArray("precipitation_probability").optInt(i))}
 val days=(0 until d.getJSONArray("time").length()).map{i->WeatherDay(d.getJSONArray("time").getString(i),d.getJSONArray("temperature_2m_min").getDouble(i).toInt(),d.getJSONArray("temperature_2m_max").getDouble(i).toInt(),d.getJSONArray("weather_code").getInt(i),d.getJSONArray("precipitation_probability_max").optInt(i),d.getJSONArray("sunrise").getString(i),d.getJSONArray("sunset").getString(i))}
 WeatherStationData(WeatherInfo(c.getDouble("temperature_2m").toInt(),c.getInt("weather_code")),c.optDouble("apparent_temperature").toInt(),c.optInt("relative_humidity_2m"),c.optDouble("wind_speed_10m").toInt(),c.optInt("wind_direction_10m"),h.optJSONArray("uv_index")?.optDouble(start)?:0.0,hours,days)
 }.getOrNull() }
@Composable
private fun WeatherChip(info: WeatherInfo) {
    val icon = when (info.code) { 0 -> "☀"; 1, 2 -> "◐"; 3 -> "☁"; 45, 48 -> "≋"; in 51..67 -> "☂"; in 71..86 -> "❄"; in 95..99 -> "⚡"; else -> "☁" }
    Text(icon + "  " + info.temperature + "°  Vilnius", color = Color.White.copy(alpha = .9f), fontSize = 16.sp, fontWeight = FontWeight.Light)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun WeatherAction(label:String,onClick:()->Unit,onRight:(()->Unit)?=null) {
    TvSurface(onClick=onClick,modifier=Modifier.onPreviewKeyEvent { event ->
        if(onRight!=null && event.type==KeyEventType.KeyDown && event.key==Key.DirectionRight) { onRight(); true } else false
    },shape=ClickableSurfaceDefaults.shape(RoundedCornerShape(18.dp)),
        colors=ClickableSurfaceDefaults.colors(containerColor=Color.White.copy(alpha=.09f),focusedContainerColor=Color.White.copy(alpha=.23f))) {
        Text(label,color=Color.White,fontSize=12.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(horizontal=15.dp,vertical=11.dp))
    }
}

@Composable
private fun WeatherStat(label:String,value:String,glyph:String) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.clip(RoundedCornerShape(18.dp))
        .background(if(focused) Color.White.copy(alpha=.16f) else Color.White.copy(alpha=.075f))
        .border(if(focused) 1.dp else 0.dp,Color.White.copy(alpha=if(focused) .42f else 0f),RoundedCornerShape(18.dp))
        .onFocusChanged { focused=it.isFocused }.focusable()
        .padding(horizontal=15.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text(glyph+"  "+label,color=Color.White.copy(alpha=.62f),fontSize=11.sp)
        Text(value,color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Medium)
    }
}

@Composable
@OptIn(ExperimentalTvMaterial3Api::class)
private fun WeatherStationScreen(city:WeatherCity,data:WeatherStationData?,tab:Int,onTab:(Int)->Unit,onCities:()->Unit,
    backgroundMode:Int,onBackgroundMode:(Int)->Unit,onBack:()->Unit) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while(true) { now=LocalDateTime.now();delay(60_000L) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start=68.dp,end=68.dp,top=28.dp,bottom=26.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Column {
                Text("AMBER WEATHER",color=Color.White.copy(alpha=.62f),fontSize=12.sp,letterSpacing=3.sp,fontWeight=FontWeight.SemiBold)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text(city.name,color=Color.White,fontSize=30.sp,fontWeight=FontWeight.Medium)
                    Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),color=Color.White.copy(alpha=.64f),fontSize=15.sp)
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                WeatherAction("⌖  CITIES",onCities,onRight=onBack)
                WeatherAction("←  HOME",onBack)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            listOf("TODAY","16 DAYS","MONTH").forEachIndexed { index,label ->
                TvSurface(onClick={onTab(index)},shape=ClickableSurfaceDefaults.shape(RoundedCornerShape(22.dp)),
                    colors=ClickableSurfaceDefaults.colors(containerColor=if(tab==index) Color.White.copy(alpha=.20f) else Color.White.copy(alpha=.055f),focusedContainerColor=Color.White.copy(alpha=.26f))) {
                    Text(label,color=Color.White,fontSize=12.sp,fontWeight=FontWeight.SemiBold,letterSpacing=1.1.sp,modifier=Modifier.padding(horizontal=21.dp,vertical=11.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            Text("WALLPAPER",color=Color.White.copy(alpha=.48f),fontSize=10.sp)
            listOf("HOME","AMBER","DYNAMIC").forEachIndexed { i,label ->
                WeatherAction(label, onClick = { onBackgroundMode(i) })
            }
        }
        Spacer(Modifier.height(18.dp))
        if(data==null) {
            Box(Modifier.fillMaxWidth().height(360.dp),contentAlignment=Alignment.Center) {
                Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text("☁",fontSize=54.sp,color=Color.White)
                    Text("Weather data is loading…",fontSize=22.sp,color=Color.White)
                    Text("Amber Weather will retry automatically.",fontSize=14.sp,color=Color.White.copy(alpha=.6f))
                }
            }
        } else when(tab) {
            0 -> Row(Modifier.fillMaxWidth().height(390.dp),horizontalArrangement=Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.Center) {
                    Text(weatherGlyph(data.current.code),fontSize=72.sp,color=Color.White)
                    Text("${data.current.temperature}°",fontSize=90.sp,lineHeight=96.sp,color=Color.White,fontWeight=FontWeight.Light)
                    Text(weatherDescription(data.current.code),fontSize=23.sp,color=Color.White,fontWeight=FontWeight.Medium)
                    Text("Feels like ${data.apparent}°",fontSize=15.sp,color=Color.White.copy(alpha=.66f))
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        WeatherStat("HUMIDITY","${data.humidity}%","◌")
                        WeatherStat("WIND","${data.wind} km/h","↗")
                        WeatherStat("UV INDEX",String.format("%.1f",data.uv),"☼")
                    }
                }
                Column(Modifier.weight(1.55f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text("NEXT 24 HOURS",color=Color.White.copy(alpha=.66f),fontSize=11.sp,letterSpacing=2.sp)
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(vertical=8.dp)) {
                        items(data.hours.take(14)) { hour ->
                            var focused by remember(hour.time) { mutableStateOf(false) }
                            Column(Modifier.width(78.dp).onFocusChanged { focused=it.isFocused }.focusable()
                                .clip(RoundedCornerShape(17.dp)).background(if(focused) Color.White.copy(alpha=.17f) else Color.White.copy(alpha=.075f))
                                .border(if(focused) 1.dp else 0.dp,Color.White.copy(alpha=if(focused) .42f else 0f),RoundedCornerShape(17.dp))
                                .padding(vertical=14.dp,horizontal=6.dp),
                                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Text(hour.time.substringAfter("T").take(5),color=Color.White.copy(alpha=.65f),fontSize=11.sp)
                                Text(weatherGlyph(hour.code),fontSize=23.sp,color=Color.White)
                                Text("${hour.temperature}°",color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Medium)
                                Text("${hour.rain}%",color=Color(0xFF9CD9FF),fontSize=10.sp)
                            }
                        }
                    }
                    val today=data.days.firstOrNull()
                    if(today!=null) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(Color.White.copy(alpha=.075f)).padding(17.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                        Column { Text("SUNRISE",fontSize=10.sp,color=Color.White.copy(alpha=.58f));Text(today.sunrise.substringAfter("T").take(5),fontSize=20.sp,color=Color.White) }
                        Text("☀",fontSize=27.sp,color=Color(0xFFFFD477))
                        Column(horizontalAlignment=Alignment.End) { Text("SUNSET",fontSize=10.sp,color=Color.White.copy(alpha=.58f));Text(today.sunset.substringAfter("T").take(5),fontSize=20.sp,color=Color.White) }
                    }
                    WeatherStat("WIND DIRECTION","${data.windDirection}°","🧭")
                }
            }
            1 -> Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                Text("16-DAY FORECAST",color=Color.White.copy(alpha=.62f),fontSize=11.sp,letterSpacing=2.sp)
                data.days.forEachIndexed { index,day ->
                    var focused by remember(day.date) { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth().height(52.dp).onFocusChanged { focused=it.isFocused }.focusable()
                        .clip(RoundedCornerShape(15.dp)).background(if(focused) Color.White.copy(alpha=.18f) else Color.White.copy(alpha=if(index==0) .13f else .055f))
                        .border(if(focused) 1.dp else 0.dp,Color.White.copy(alpha=if(focused) .42f else 0f),RoundedCornerShape(15.dp)).padding(horizontal=16.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Text(if(index==0) "Today" else runCatching { java.time.LocalDate.parse(day.date).dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() } }.getOrDefault(day.date),
                            color=Color.White,fontSize=15.sp,modifier=Modifier.width(118.dp))
                        Text(weatherGlyph(day.code),fontSize=24.sp,color=Color.White)
                        Text(weatherDescription(day.code),fontSize=12.sp,color=Color.White.copy(alpha=.68f),modifier=Modifier.weight(1f))
                        Text("${day.rain}%",color=Color(0xFF9CD9FF),fontSize=12.sp,modifier=Modifier.width(40.dp))
                        Text("${day.min}°",color=Color.White.copy(alpha=.58f),fontSize=15.sp)
                        Box(Modifier.width(140.dp).height(7.dp).clip(CircleShape).background(Color.White.copy(alpha=.12f))) {
                            Box(Modifier.fillMaxWidth(((day.max-day.min+8).coerceIn(5,35))/35f).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFF7CC8FF),Color(0xFFFFC46B)))))
                        }
                        Text("${day.max}°",color=Color.White,fontSize=15.sp)
                    }
                }
            }
            else -> WeatherMonthView(data.days)
        }
    }
}

@Composable
private fun WeatherMonthView(days:List<WeatherDay>) {
    val today=remember { java.time.LocalDate.now() }
    val start=today.withDayOfMonth(1);val total=today.lengthOfMonth();val offset=start.dayOfWeek.value%7
    Column(Modifier.fillMaxWidth().height(470.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Text(today.format(DateTimeFormatter.ofPattern("MMMM yyyy")),color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Medium)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            listOf("SUN","MON","TUE","WED","THU","FRI","SAT").forEach { Text(it,color=Color.White.copy(alpha=.52f),fontSize=10.sp,modifier=Modifier.weight(1f)) }
        }
        val rows=(offset+total+6)/7
        Column(Modifier.fillMaxWidth().weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            repeat(rows) { week -> Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                repeat(7) { col ->
                    val n=week*7+col-offset+1
                    val forecast=days.firstOrNull { d -> runCatching { val date=java.time.LocalDate.parse(d.date);date.dayOfMonth==n && date.month==today.month }.getOrDefault(false) }
                    var focused by remember(n) { mutableStateOf(false) }
                    Column(Modifier.weight(1f).fillMaxHeight().onFocusChanged { focused=it.isFocused }.focusable()
                        .clip(RoundedCornerShape(11.dp)).background(if(focused) Color.White.copy(alpha=.18f) else if(n==today.dayOfMonth) Color.White.copy(alpha=.16f) else Color.White.copy(alpha=.055f))
                        .border(if(focused) 1.dp else 0.dp,Color.White.copy(alpha=if(focused) .42f else 0f),RoundedCornerShape(11.dp)).padding(7.dp),
                        verticalArrangement=Arrangement.SpaceBetween) {
                        if(n in 1..total) {
                            Text(n.toString(),color=Color.White,fontSize=12.sp)
                            Text(forecast?.let { weatherGlyph(it.code) } ?: "·",color=Color.White,fontSize=18.sp)
                            Text(forecast?.let { "${it.max}°/${it.min}°" } ?: "—",color=Color.White.copy(alpha=.65f),fontSize=10.sp,maxLines=1)
                        }
                    }
                }
            } }
        }
        val lastForecastDate=days.lastOrNull()?.date?.let { runCatching { java.time.LocalDate.parse(it).format(DateTimeFormatter.ofPattern("d MMM")) }.getOrNull() }
        Text(lastForecastDate?.let { "Forecast data available through $it. Later dates are outside the reliable forecast window." } ?: "Forecast data is temporarily unavailable.",color=Color.White.copy(alpha=.48f),fontSize=10.sp)
    }
}

@Composable
private fun WeatherCityDialog(cities:List<WeatherCity>,selected:Int,onSelect:(Int)->Unit,onAdd:(WeatherCity)->Unit,onRemove:(Int)->Unit,onClose:()->Unit) {
    val options=listOf(WeatherCity("Vilnius",54.6872,25.2797,"Europe/Vilnius"),WeatherCity("Kaunas",54.8985,23.9036,"Europe/Vilnius"),
        WeatherCity("Klaipėda",55.7033,21.1443,"Europe/Vilnius"),WeatherCity("Riga",56.9496,24.1052,"Europe/Riga"),
        WeatherCity("Tallinn",59.437,24.7536,"Europe/Tallinn"),WeatherCity("Warsaw",52.2297,21.0122,"Europe/Warsaw"),
        WeatherCity("London",51.5072,-.1276,"Europe/London"),WeatherCity("Berlin",52.52,13.405,"Europe/Berlin"),
        WeatherCity("Paris",48.8566,2.3522,"Europe/Paris"),WeatherCity("New York",40.7128,-74.006,"America/New_York"),
        WeatherCity("Antalya",36.8969,30.7133,"Europe/Istanbul"),WeatherCity("Limassol",34.7071,33.0226,"Asia/Nicosia"))
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(options) }
    var searching by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    Dialog(onDismissRequest=onClose) {
        Column(Modifier.width(550.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xF21A252E)).border(1.dp,Color.White.copy(alpha=.16f),RoundedCornerShape(26.dp)).padding(24.dp),
            verticalArrangement=Arrangement.spacedBy(11.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                Text("Weather cities",color=Color.White,fontSize=24.sp,fontWeight=FontWeight.SemiBold);WeatherAction("DONE",onClose)
            }
            cities.forEachIndexed { i,c ->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    WeatherAction((if(i==selected) "✓  " else "")+c.name, onClick = { onSelect(i) })
                    if(cities.size>1) WeatherAction("REMOVE", onClick = { onRemove(i) })
                }
            }
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value=query,onValueChange={query=it},label={Text("Search any city",color=Color.White.copy(alpha=.7f))},singleLine=true,modifier=Modifier.weight(1f))
                WeatherAction(if(searching) "…" else "SEARCH", onClick = {
                    if(query.isNotBlank()) scope.launch { searching=true; results=geocodeWeatherCities(query); searching=false }
                })
            }
            LazyColumn(Modifier.heightIn(max=180.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                items(results.filter { c -> cities.none { it.name.equals(c.name,true) } },key={it.name+it.latitude}) { c ->
                    WeatherAction("+  " + c.name, onClick = { onAdd(c) })
                }
            }
            if(results.isEmpty() && !searching) Text("No matching city. Try another spelling.",color=Color.White.copy(alpha=.55f),fontSize=11.sp)
        }
    }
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
    var surfaceChoice by remember { mutableIntStateOf(prefs.getInt(KEY_SURFACE, 0).coerceIn(0, 9)) }
    val accentColors = listOf(Color(0xFF78B7FF),Color(0xFFB69CFF),Color(0xFF72D6C1),Color(0xFFFFB86B),Color(0xFFFF82A8),Color(0xFFD0D5DA),Color(0xFFFFA6C9),Color(0xFFFFD166),Color(0xFFFF9B85),Color(0xFFC5A3FF),Color(0xFFA8D98B))
    val surfaceColors = listOf(Color(0xFF17232C),Color(0xFF101820),Color(0xFF25212F),Color(0xFF202A24),Color(0xFF282828),Color(0xFF352432),Color(0xFF382F1D),Color(0xFF3A2925),Color(0xFF29233A),Color(0xFF263329))
    val glassSurface = if (themeMode == 1) Color(0xDDEEF2F6) else surfaceColors[surfaceChoice].copy(alpha = .78f)
    val glassFocus = accentColors[accentChoice].copy(alpha = if (themeMode == 1) .34f else .30f)
    // App discovery + icon rendering run off the main thread; the splash stays up until the dock icons are ready.
    var apps by remember { mutableStateOf<List<InstalledTvApp>>(emptyList()) }
    var appsLoaded by remember { mutableStateOf(false) }
    var screen by remember { mutableStateOf(Screen.HOME) }
    var iconMode by remember { mutableIntStateOf(prefs.getInt(KEY_ICON_MODE, if (prefs.getBoolean(KEY_MONO, false)) 1 else 0).coerceIn(0, 2)) }
    val mono = iconMode != 0
    var removeIconBackground by remember { mutableStateOf(prefs.getBoolean(KEY_ICON_NO_BG, false)) }
    var iconPackPackage by remember { mutableStateOf(prefs.getString(KEY_ICON_PACK, "") ?: "") }
    var showIconPackPicker by remember { mutableStateOf(false) }
    var installedIconPacks by remember { mutableStateOf<List<InstalledIconPack>>(emptyList()) }
    var whiconsPackAvailable by remember { mutableStateOf(hasWhiconsArchive(context)) }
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
    var showWeather by remember { mutableStateOf(prefs.getBoolean(KEY_WEATHER, false)) }
    var showAppNames by remember { mutableStateOf(prefs.getBoolean(KEY_SHOW_APP_NAMES, true)) }
    var desktopKenBurns by remember { mutableStateOf(prefs.getBoolean("desktop_ken_burns_enabled", false)) }
    var desktopKenBurnsSpeed by remember { mutableFloatStateOf(prefs.getFloat("desktop_ken_burns_speed", 1f).coerceIn(.5f, 1.5f)) }
    var desktopKenBurnsZoom by remember { mutableFloatStateOf(prefs.getFloat("desktop_ken_burns_zoom", 1.06f).coerceIn(1.02f, 1.15f)) }
    var dockNoise by remember { mutableIntStateOf(prefs.getInt("dock_noise_level", 18).coerceIn(0, 100)) }
    var dockBounceIntensity by remember { mutableFloatStateOf(prefs.getFloat("dock_bounce_intensity", 1f).coerceIn(0f, 2f)) }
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
        // Bounce intensity 0 = critically damped (pure glide); higher values allow overshoot.
        val damping = (1f - 0.22f * dockBounceIntensity).coerceIn(0.5f, 1f)
        homeScroller.dampingRatio = damping
        homeScroller.stiffness = 420f
        dockScroller.dampingRatio = damping
        dockScroller.stiffness = 380f
    }
    var weather by remember { mutableStateOf<WeatherInfo?>(null) }
    var weatherCities by remember { mutableStateOf(loadWeatherCities(prefs)) }
    var selectedWeatherCity by remember { mutableIntStateOf(prefs.getInt("weather_selected_city",0).coerceIn(0,weatherCities.lastIndex)) }
    var weatherStation by remember { mutableStateOf<WeatherStationData?>(null) }
    var weatherTab by remember { mutableIntStateOf(0) }
    var showCityPicker by remember { mutableStateOf(false) }
    var weatherBackgroundMode by remember { mutableIntStateOf(prefs.getInt(KEY_WEATHER_BACKGROUND,0).coerceIn(0,2)) }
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
        appsLoaded = true
        installedIconPacks = withContext(Dispatchers.Default) {
            runCatching { loadInstalledIconPacks(context.packageManager) }.getOrDefault(emptyList())
        }
    }
    var splashVisible by remember { mutableStateOf(true) }
    fun saveDock(value: List<String>) { dock = value; prefs.edit().putString(KEY_DOCK, value.joinToString("|")).apply() }
    fun moveDockItem(index: Int, delta: Int) { val target = index + delta; if (target in dock.indices) { val next = dock.toMutableList(); val item = next.removeAt(index); next.add(target, item); saveDock(next) } }
    fun launch(app: InstalledTvApp) {
        runCatching { context.startActivity(Intent(Intent.ACTION_MAIN).setClassName(app.packageName, app.activityName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    BackHandler(showCityPicker || showAddDockDialog || dockActionPackage != null || movingDockPackage != null || screen != Screen.HOME || dockWiggle) {
        when { showCityPicker -> showCityPicker = false; showAddDockDialog -> showAddDockDialog = false; dockActionPackage != null -> dockActionPackage = null; movingDockPackage != null -> movingDockPackage = null; dockWiggle -> dockWiggle = false; else -> screen = if (screen == Screen.MANAGE_DOCK) Screen.SETTINGS else Screen.HOME }
    }
    LaunchedEffect(showWeather,wakeRefreshTick,selectedWeatherCity,weatherCities,screen) {
        if(showWeather || screen==Screen.WEATHER) while(true) { val result=fetchWeatherStation(weatherCities.getOrNull(selectedWeatherCity)?:defaultWeatherCity);weatherStation=result;weather=result?.current;delay(if(result==null)120_000L else 20*60_000L) } else { weather=null;weatherStation=null }
    }
    // Dismiss the splash as soon as the apps are ready (was a fixed 1.8 s delay); hard cap as a safety net.
    LaunchedEffect(appsLoaded) { if (appsLoaded) { delay(450); splashVisible = false } }
    LaunchedEffect(Unit) { delay(6000); splashVisible = false }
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
    val font = remember(fontChoice) { fontFamilyForChoice(fontChoice) }

    CompositionLocalProvider(LocalAmberPalette provides AmberPalette(glassSurface, glassFocus, accentColors[accentChoice], if (themeMode == 1) Color.White.copy(alpha = .9f) else Color.White.copy(alpha = .38f), if (themeMode == 1) Color(0xFF17232C) else Color.White, if (themeMode == 1) Color(0xFF52616A) else Color.White.copy(alpha = .58f))) {
    Box(Modifier.fillMaxSize().background(surfaceColors[surfaceChoice])) {
        if(screen==Screen.HOME || (screen==Screen.WEATHER && weatherBackgroundMode==0)) wallpaperItems.getOrNull(wallpaperChoice)?.let { wallpaper ->
            HomeWallpaper(wallpaper.url,desktopKenBurns,desktopKenBurnsSpeed,desktopKenBurnsZoom){homeScroller.isMoving.value||dockScroller.isMoving.value}
        } else if(screen==Screen.WEATHER && weatherBackgroundMode==1) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF244D69),Color(0xFF162F43),Color(0xFF101820)))))
        } else if(screen==Screen.WEATHER && weatherBackgroundMode==2) {
            val code=weatherStation?.current?.code?:0
            val url=when { code in 51..67 || code in 80..82 -> "https://images.unsplash.com/photo-1519692933481-e162a57d6721?w=2400"; code in 71..86 -> "https://images.unsplash.com/photo-1418985991508-e47386d96a71?w=2400"; code in 95..99 -> "https://images.unsplash.com/photo-1500673922987-e212871fec22?w=2400"; else -> "https://images.unsplash.com/photo-1500530855697-b586d89ba3ee?w=2400" }
            AsyncImage(url,"Weather wallpaper",Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color(0x990B121A)))
        }
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                if (targetState == Screen.WEATHER) {
                    (slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(420, easing = FastOutSlowInEasing)) + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(380, easing = FastOutSlowInEasing)) + fadeOut(tween(260)))
                } else if (initialState == Screen.WEATHER) {
                    (slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(420, easing = FastOutSlowInEasing)) + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(380, easing = FastOutSlowInEasing)) + fadeOut(tween(260)))
                } else {
                    (fadeIn(tween(260, easing = FastOutSlowInEasing)) + scaleIn(initialScale = .94f, animationSpec = spring(dampingRatio = .72f, stiffness = 260f))) togetherWith
                        (fadeOut(tween(160)) + scaleOut(targetScale = 1.03f, animationSpec = tween(200, easing = FastOutSlowInEasing)))
                }
            },
            label = "amber-screen-transition"
        ) { activeScreen ->
        when (activeScreen) {
            Screen.WEATHER -> WeatherStationScreen(city=weatherCities.getOrNull(selectedWeatherCity)?:defaultWeatherCity,data=weatherStation,tab=weatherTab,
                onTab={weatherTab=it},onCities={showCityPicker=true},backgroundMode=weatherBackgroundMode,
                onBackgroundMode={weatherBackgroundMode=it;prefs.edit().putInt(KEY_WEATHER_BACKGROUND,it).apply()},onBack={screen=Screen.HOME})
            Screen.HOME -> {
                val homeApps = dock.mapNotNull { p -> apps.find { it.packageName == p } }
                if (homeLayout == 0) {
                    // ============================== DOCK (frosted glass, bottom) ==============================
                    Box(Modifier.fillMaxSize()) {
                        Row(Modifier.fillMaxWidth().padding(start = 72.dp, end = 76.dp, top = 24.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            HomeClock(font, showWeather, weather)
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
                                        Brush.verticalGradient(
                                            listOf(
                                                LocalAmberPalette.current.surface.copy(alpha = .58f),
                                                LocalAmberPalette.current.surface.copy(alpha = .62f),
                                                LocalAmberPalette.current.surface.copy(alpha = .84f)
                                            )
                                        )
                                    )
                                    .drawWithCache {
                                        val level = dockNoise
                                        val lights = ArrayList<androidx.compose.ui.geometry.Offset>()
                                        val darks = ArrayList<androidx.compose.ui.geometry.Offset>()
                                        if (level > 0) {
                                            val random = kotlin.random.Random(7319)
                                            val dotCount = (size.width * size.height / 105f * level / 100f).toInt()
                                            repeat(dotCount) {
                                                val point = androidx.compose.ui.geometry.Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
                                                if (random.nextBoolean()) lights.add(point) else darks.add(point)
                                            }
                                        }
                                        val grainAlpha = .11f * level / 100f
                                        onDrawWithContent {
                                            drawContent()
                                            if (lights.isNotEmpty()) drawPoints(lights, PointMode.Points, Color.White.copy(alpha = grainAlpha), 1.3.dp.toPx(), StrokeCap.Round)
                                            if (darks.isNotEmpty()) drawPoints(darks, PointMode.Points, Color.Black.copy(alpha = grainAlpha), 1.6.dp.toPx(), StrokeCap.Round)
                                        }
                                    }
                                    .border(1.dp, Color.White.copy(alpha = .18f), dockShape)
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
                                            onLeftEdge = { screen = Screen.WEATHER },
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
                            HomeClock(font, showWeather, weather, large = true, alignEnd = true)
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
                                            itemIndex = lazyIndex, onLeftEdge = { screen = Screen.WEATHER },
                                            onClick = { if (movingDockPackage == app.packageName) movingDockPackage = null else launch(app) },
                                            onLongPress = { dockActionPackage = app.packageName },
                                            onMove = { delta -> moveDockItem(index, delta) },
                                            onFocused = { homeScroller.follow(app.packageName, lazyIndex, 0.34f) })
                                    }
                                }
                                item(key = "home_add_app") {
                                    ListAddEntry(homeSide, homeFontSize, homeIconSize, onClick = { showAddDockDialog = true },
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
            Screen.SETTINGS -> SettingsScreen(iconMode, removeIconBackground, fontChoice, wallpaperChoice, wallpaperItems.size, showAppNames,
                themeMode = themeMode, accentChoice = accentChoice, surfaceChoice = surfaceChoice,
                onTheme = { themeMode = it; prefs.edit().putInt(KEY_THEME_MODE, themeMode).apply() },
                onAccent = { accentChoice = it; prefs.edit().putInt(KEY_ACCENT, accentChoice).apply() },
                onSurface = { surfaceChoice = it; prefs.edit().putInt(KEY_SURFACE, surfaceChoice).apply() },
                onIconMode = { iconMode = it; prefs.edit().putInt(KEY_ICON_MODE, iconMode).putBoolean(KEY_MONO, iconMode != 0).apply() },
                onIconBackground = { removeIconBackground = it; prefs.edit().putBoolean(KEY_ICON_NO_BG, it).apply() },
                iconPackName = if (iconPackPackage == BUILTIN_CLEAR_PACK) "Amber Clear · no background" else installedIconPacks.firstOrNull { it.packageName == iconPackPackage }?.label ?: if (iconPackPackage.isBlank()) "Default icons" else "Unavailable",
                onIconPack = { showIconPackPicker = true },
                onShowAppNames = { showAppNames = it; prefs.edit().putBoolean(KEY_SHOW_APP_NAMES, it).apply() },
                onFont = { fontChoice = it; prefs.edit().putInt(KEY_FONT, fontChoice).apply() },
                onWallpaper = { screen = Screen.WALLPAPERS },
                showWeather = showWeather,
                onWeather = { showWeather = it; prefs.edit().putBoolean(KEY_WEATHER, it).apply() },
                onAmbient = { screen = Screen.AMBIENT },
                onSystem = { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } },
                onDefaultLauncher = { screen = Screen.LAUNCHER },
                desktopKenBurns = desktopKenBurns,
                desktopKenBurnsSpeed = desktopKenBurnsSpeed,
                desktopKenBurnsZoom = desktopKenBurnsZoom,
                dockNoise = dockNoise,
                onDockNoise = { level -> dockNoise = level; prefs.edit().putInt("dock_noise_level", level).apply() },
                dockBounceIntensity = dockBounceIntensity,
                onDockBounceIntensity = { value -> dockBounceIntensity = value; prefs.edit().putFloat("dock_bounce_intensity", value).apply() },
                homeLayout = homeLayout, onHomeLayout = { homeLayout = it; prefs.edit().putInt("home_layout", it).apply() },
                homeSide = homeSide, onHomeSide = { homeSide = it; prefs.edit().putInt("home_side", it).apply() },
                homeContentMode = homeContentMode, onHomeContentMode = { homeContentMode = it; prefs.edit().putInt("home_content_mode", it).apply() },
                homeIconPosition = homeIconPosition, onHomeIconPosition = { homeIconPosition = it; prefs.edit().putInt("home_icon_position", it).apply() },
                homeFontSize = homeFontSize, onHomeFontSize = { homeFontSize = it; prefs.edit().putInt("list_font_size", it).apply() },
                homeIconSize = homeIconSize, onHomeIconSize = { homeIconSize = it; prefs.edit().putInt("list_icon_size", it).apply() },
                onDesktopKenBurns = { enabled -> desktopKenBurns = enabled; prefs.edit().putBoolean("desktop_ken_burns_enabled", enabled).apply() },
                onDesktopKenBurnsSpeed = { speed -> desktopKenBurnsSpeed = speed; prefs.edit().putFloat("desktop_ken_burns_speed", speed).apply() },
                onDesktopKenBurnsZoom = { zoom -> desktopKenBurnsZoom = zoom; prefs.edit().putFloat("desktop_ken_burns_zoom", zoom).apply() },
                onBack = { screen = Screen.HOME })
            Screen.AMBIENT -> AmbientSettingsScreen(prefs, onBack = { screen = Screen.SETTINGS }, onStartNow = { runCatching { context.startActivity(Intent(context, AmberAmbientActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } })
            Screen.LAUNCHER -> LauncherSwitcherScreen(
                onBack = { screen = Screen.SETTINGS },
                onAmberTv = {
                    val manager = if (android.os.Build.VERSION.SDK_INT >= 29) context.getSystemService(android.app.role.RoleManager::class.java) else null
                    val request = manager?.takeIf { it.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME) }?.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME)
                    if (request != null) runCatching { context.startActivity(request) }.onFailure { openHomeSettings(context) } else openHomeSettings(context)
                },
                onGoogleTv = {
                    val googlePackage = "com.google.android.apps.tv.launcherx"
                    val disabled = runCatching { !context.packageManager.getApplicationInfo(googlePackage, PackageManager.MATCH_DISABLED_COMPONENTS).enabled }.getOrDefault(false)
                    if (disabled) {
                        runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$googlePackage"))) }.onFailure { openHomeSettings(context) }
                    } else openHomeSettings(context)
                },
                onHomeButtonHelper = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            )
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
        if (showCityPicker) WeatherCityDialog(
            cities=weatherCities,selected=selectedWeatherCity,
            onSelect={selectedWeatherCity=it;prefs.edit().putInt("weather_selected_city",it).apply();showCityPicker=false},
            onAdd={city -> if(weatherCities.none{it.name.equals(city.name,true)}){weatherCities=weatherCities+city;saveWeatherCities(prefs,weatherCities);selectedWeatherCity=weatherCities.lastIndex;prefs.edit().putInt("weather_selected_city",selectedWeatherCity).apply()};showCityPicker=false},
            onRemove={i -> if(weatherCities.size>1){val next=weatherCities.filterIndexed{index,_->index!=i};weatherCities=next;saveWeatherCities(prefs,next);selectedWeatherCity=when{selectedWeatherCity>i->selectedWeatherCity-1;selectedWeatherCity==i->(i-1).coerceAtLeast(0);else->selectedWeatherCity}.coerceAtMost(next.lastIndex);prefs.edit().putInt("weather_selected_city",selectedWeatherCity).apply()}},
            onClose={showCityPicker=false}
        )
        if (dockActionPackage != null) {
            val selectedApp = apps.firstOrNull { it.packageName == dockActionPackage }
            if (selectedApp != null) DockActionDialog(selectedApp, onDismiss = { dockActionPackage = null },
                onMove = { movingDockPackage = selectedApp.packageName; dockActionPackage = null },
                onRemove = { saveDock(dock - selectedApp.packageName); dockActionPackage = null })
        }
        if (showIconPackPicker) IconPackPickerDialog(installedIconPacks, iconPackPackage, whiconsAvailable = whiconsPackAvailable, onSelect = { pack -> iconPackPackage = pack; prefs.edit().putString(KEY_ICON_PACK, pack).apply(); showIconPackPicker = false }, onClose = { showIconPackPicker = false })
        if (showProfiles) ProfilePickerDialog(profiles, activeProfileId,
            onSelect = { p -> activeProfileId=p.id; saveProfiles(context,profiles,p.id); showProfiles=false; activity?.recreate() },
            onAdd = { val id="profile_${System.currentTimeMillis()}"; val name=if(profiles.none { it.name=="Dukra" }) "Dukra" else "Profilis ${profiles.size+1}"; profiles=profiles+LocalProfile(id,name); saveProfiles(context,profiles,activeProfileId) },
            onDelete = { p -> if(profiles.size>1 && p.id!=activeProfileId) { profiles=profiles.filterNot { it.id==p.id }; context.getSharedPreferences("amber_tv_${p.id}",0).edit().clear().apply(); saveProfiles(context,profiles,activeProfileId) } },
            onRename = { renameProfile = it },
            onClose = { showProfiles=false })
        renameProfile?.let { profile -> ProfileRenameDialog(profile.name, onSave = { newName -> profiles=profiles.map { if(it.id==profile.id) it.copy(name=newName) else it }; saveProfiles(context,profiles,activeProfileId); renameProfile=null }, onClose = { renameProfile=null }) }
        if (showAddDockDialog) AddDockDialog(apps, dock, iconMode, removeIconBackground, font,
            onApply = { selected -> saveDock(selected.map { it.packageName }) }, onClose = { showAddDockDialog = false })
        AnimatedVisibility(visible = splashVisible, exit = fadeOut(tween(420))) { AmberBootSplash() }
    }
    }
}

@Composable
private fun AmberBootSplash() {
    val context = LocalContext.current
    val icon = remember { context.packageManager.getApplicationIcon(context.packageName).toBitmap(320, 320).asImageBitmap() }
    val transition = rememberInfiniteTransition(label = "amber-glow")
    val glowAlpha = transition.animateFloat(0.07f, 0.13f, infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow-alpha")
    val scale = transition.animateFloat(0.985f, 1.015f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "scale")
    Box(Modifier.fillMaxSize().background(Color(0xFF050607)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(contentAlignment = Alignment.Center) {
                // Glow follows the crystal silhouette and stays clear of the wordmark.
                Image(
                    icon,
                    null,
                    Modifier.size(62.dp).graphicsLayer { alpha = glowAlpha.value }.blur(7.dp),
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(Color(0xFFFFA52B))
                )
                Image(
                    icon,
                    "Amber crystal",
                    Modifier.size(58.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value },
                    contentScale = ContentScale.Fit
                )
            }
            Text("AMBER TV", color = Color.White.copy(alpha = 0.88f), fontSize = 7.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp)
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
private fun SettingsScreen(iconMode: Int, removeIconBackground: Boolean, fontChoice: Int, wallpaperChoice: Int, wallpaperCount: Int, showAppNames: Boolean, themeMode: Int, accentChoice: Int, surfaceChoice: Int, onTheme: (Int) -> Unit, onAccent: (Int) -> Unit, onSurface: (Int) -> Unit, onShowAppNames: (Boolean) -> Unit, showWeather: Boolean, onWeather: (Boolean) -> Unit, onIconMode: (Int) -> Unit, onIconBackground: (Boolean) -> Unit, iconPackName: String, onIconPack: () -> Unit, onFont: (Int) -> Unit, onWallpaper: () -> Unit, onAmbient: () -> Unit, onSystem: () -> Unit, onDefaultLauncher: () -> Unit, desktopKenBurns: Boolean, desktopKenBurnsSpeed: Float, desktopKenBurnsZoom: Float, dockNoise: Int, onDockNoise: (Int) -> Unit, dockBounceIntensity: Float, onDockBounceIntensity: (Float) -> Unit, homeLayout: Int, onHomeLayout: (Int) -> Unit, homeSide: Int, onHomeSide: (Int) -> Unit, homeContentMode: Int, onHomeContentMode: (Int) -> Unit, homeIconPosition: Int, onHomeIconPosition: (Int) -> Unit, homeFontSize: Int, onHomeFontSize: (Int) -> Unit, homeIconSize: Int, onHomeIconSize: (Int) -> Unit, onDesktopKenBurns: (Boolean) -> Unit, onDesktopKenBurnsSpeed: (Float) -> Unit, onDesktopKenBurnsZoom: (Float) -> Unit, onBack: () -> Unit) {
    var choiceDialog by remember { mutableStateOf<SettingsChoice?>(null) }
    var category by remember { mutableIntStateOf(0) }
    val palette = LocalAmberPalette.current
    val categories = listOf("Appearance" to "✦", "Home screen" to "⌂", "Dock & icons" to "◈", "Wallpaper & motion" to "▧", "Ambient & weather" to "◷", "System" to "⚙")
    val iconModes = listOf("Full color", "Monochrome", "Mono · color on focus")
    val fonts = listOf("Sans Serif", "Serif", "Monospace") + googleFontNames.map { "Google · $it" }
    val accents = listOf("Ice blue", "Lavender", "Mint", "Amber", "Rose", "Neutral", "Pink", "Soft yellow", "Peach", "Lilac", "Sage")
    val tints = listOf("Deep blue", "Midnight", "Plum", "Forest", "Graphite", "Berry", "Honey", "Rosewood", "Violet", "Sage")
    val speeds = listOf(.5f, .75f, 1f, 1.25f, 1.5f)
    val speedLabels = listOf("0.5×", "0.75×", "1.0×", "1.25×", "1.5×")
    val zooms = listOf(1.02f, 1.04f, 1.06f, 1.08f, 1.10f, 1.12f, 1.15f)
    val zoomLabels = listOf("2%", "4%", "6%", "8%", "10%", "12%", "15%")
    val grainLabels = listOf("Off", "10%", "20%", "30%", "40%", "50%", "60%", "70%", "80%", "90%", "100%")
    val paneShape = RoundedCornerShape(32.dp)
    Row(
        Modifier.fillMaxSize().padding(start = 76.dp, end = 76.dp, top = 30.dp, bottom = 30.dp),
        horizontalArrangement = Arrangement.spacedBy(30.dp)
    ) {
        Column(Modifier.width(310.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ScreenTitle("Settings", onBack)
            Text("Make Amber TV feel like yours", color = palette.text.copy(alpha = .6f), fontSize = 14.sp, modifier = Modifier.padding(start = 66.dp, bottom = 14.dp))
            categories.forEachIndexed { index, entry ->
                SettingsRailItem(entry.first, entry.second, selected = category == index, onFocus = { category = index })
            }
        }
        Box(
            Modifier.weight(1f).fillMaxHeight().clip(paneShape)
                .background(palette.surface.copy(alpha = .46f))
                .border(1.dp, palette.border.copy(alpha = .5f), paneShape)
        ) {
            AnimatedContent(
                targetState = category,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(300, easing = FastOutSlowInEasing)) + slideInVertically(animationSpec = spring(dampingRatio = .72f, stiffness = 260f)) { fullHeight -> fullHeight / 9 * dir } + scaleIn(initialScale = .975f, animationSpec = tween(300, easing = FastOutSlowInEasing))) togetherWith
                        (fadeOut(tween(150)) + slideOutVertically(animationSpec = tween(150)) { fullHeight -> -fullHeight / 24 } + scaleOut(targetScale = .985f, animationSpec = tween(150)))
                },
                label = "settings-pane"
            ) { current ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (current) {
                        0 -> {
                            item { SettingsGlassRow("Theme", if (themeMode == 0) "Dark" else "Light", "Switch light and dark appearance", "◐", onClick = { choiceDialog = SettingsChoice("Theme", listOf("Dark", "Light"), themeMode, onTheme) }) }
                            item { SettingsGlassRow("Accent colour", accents[accentChoice.coerceIn(accents.indices)], "Change focus and highlight colour", "✦", onClick = { choiceDialog = SettingsChoice("Accent colour", accents, accentChoice, onAccent) }) }
                            item { SettingsGlassRow("Glass tint", tints[surfaceChoice.coerceIn(tints.indices)], "Change translucent surface tone", "◧", onClick = { choiceDialog = SettingsChoice("Glass tint", tints, surfaceChoice, onSurface) }) }
                            item { SettingsGlassRow("Typography", fonts[fontChoice.coerceIn(fonts.indices)], "Change the system typeface", "Aa", onClick = { choiceDialog = SettingsChoice("Typography", fonts, fontChoice, onFont) }) }
                        }
                        1 -> {
                            item { SettingsGlassRow("Layout", if (homeLayout == 0) "Dock" else "List", "Dock: frosted glass bar at the bottom · List: big type on the wallpaper", "▤", onClick = { choiceDialog = SettingsChoice("Home layout", listOf("Dock", "List"), homeLayout, onHomeLayout) }) }
                            if (homeLayout == 1) {
                            item { SettingsGlassRow("Position", if (homeSide == 0) "Left" else "Right", "Place the app list on either side", "↔", onClick = { choiceDialog = SettingsChoice("Home position", listOf("Left", "Right"), homeSide, onHomeSide) }) }
                            item { SettingsGlassRow("Content", listOf("Icons only", "Icons and text", "Text only")[homeContentMode], "Choose what each app entry displays", "◈", onClick = { choiceDialog = SettingsChoice("Home content", listOf("Icons only", "Icons and text", "Text only"), homeContentMode, onHomeContentMode) }) }
                            item { SettingsGlassRow("Icon position", if (homeIconPosition == 0) "Left / Top" else "Right / Bottom", "Choose the icon placement relative to its label", "⇄", onClick = { choiceDialog = SettingsChoice("Home icon position", listOf("Left / Top", "Right / Bottom"), homeIconPosition, onHomeIconPosition) }) }
                            item { SettingsGlassRow("Font size", "$homeFontSize sp", "Set the app label size", "Aa", onClick = { val v = listOf(24, 28, 32, 36, 40, 44, 48, 56, 64); choiceDialog = SettingsChoice("Home font size", v.map { "$it sp" }, v.indexOf(homeFontSize).coerceAtLeast(0)) { onHomeFontSize(v[it]) } }) }
                            item { SettingsGlassRow("Font family", fonts[fontChoice.coerceIn(fonts.indices)], "Change the Home app label typeface", "Aa", onClick = { choiceDialog = SettingsChoice("Typography", fonts, fontChoice, onFont) }) }
                            item { SettingsGlassRow("Icon size", "$homeIconSize dp", "Adjust the app icon dimensions", "▣", onClick = { val v = listOf(20, 24, 28, 32, 36, 42, 48, 56, 64); choiceDialog = SettingsChoice("Home icon size", v.map { "$it dp" }, v.indexOf(homeIconSize).coerceAtLeast(0)) { onHomeIconSize(v[it]) } }) }
                            }
                        }
                        2 -> {
                            item { SettingsGlassRow("Icon style", iconModes[iconMode.coerceIn(iconModes.indices)], "Choose how app icons look", "◈", onClick = { choiceDialog = SettingsChoice("Icon style", iconModes, iconMode, onIconMode) }) }
                            item { SettingsToggleRow("Hide icon background", "Remove adaptive icon background where supported", "◉", removeIconBackground) { onIconBackground(!removeIconBackground) } }
                            item { SettingsGlassRow("Icon pack", iconPackName, "Amber Clear (built in, no backgrounds) or an installed pack", "◈", onClick = onIconPack) }
                            item { SettingsToggleRow("App names", "Show names below Dock icons (off = larger icons)", "Aa", showAppNames) { onShowAppNames(!showAppNames) } }
                            item { SettingsGlassRow("Dock grain", if (dockNoise == 0) "Off" else "$dockNoise%", "Fine noise texture on the frosted-glass Dock", "▦", onClick = { choiceDialog = SettingsChoice("Dock grain", grainLabels, (dockNoise / 10).coerceIn(0, 10)) { onDockNoise(if (it == 0) 0 else it * 10) } }) }
                            item { SettingsGlassRow("Dock bounce intensity", if (dockBounceIntensity == 0f) "Off" else "${(dockBounceIntensity * 100).toInt()}%", "Control how strongly the Dock reacts when moving focus", "↕", onClick = { choiceDialog = SettingsChoice("Dock bounce intensity", listOf("Off", "25%", "50%", "75%", "100%", "125%", "150%", "175%", "200%"), (dockBounceIntensity * 4).toInt().coerceIn(0, 8)) { onDockBounceIntensity(it * .25f) } }) }
                        }
                        3 -> {
                            item { SettingsGlassRow("Wallpapers", "${wallpaperChoice + 1} of $wallpaperCount", "Online library · choose your look", "▧", onClick = onWallpaper) }
                            item { SettingsToggleRow("Desktop Ken Burns", "Subtle zoom and pan on the Home background", "◫", desktopKenBurns) { onDesktopKenBurns(!desktopKenBurns) } }
                            if (desktopKenBurns) {
                                item { SettingsGlassRow("Motion speed", speedLabels[speeds.indexOf(desktopKenBurnsSpeed).coerceAtLeast(0)], "Choose how quickly the wallpaper moves", "↗", onClick = { choiceDialog = SettingsChoice("Desktop motion speed", speedLabels, speeds.indexOf(desktopKenBurnsSpeed).coerceAtLeast(0)) { onDesktopKenBurnsSpeed(speeds[it]) } }) }
                                item { SettingsGlassRow("Zoom amount", "${((desktopKenBurnsZoom - 1f) * 100).toInt()}%", "Choose the amount of zoom", "⊕", onClick = { choiceDialog = SettingsChoice("Desktop zoom", zoomLabels, zooms.indexOf(desktopKenBurnsZoom).coerceAtLeast(0)) { onDesktopKenBurnsZoom(zooms[it]) } }) }
                            }
                        }
                        4 -> {
                            item { SettingsGlassRow("Amber Ambient", "Customize", "Clock, date, slideshow, OLED dimming", "◷", onClick = onAmbient) }
                            item { SettingsToggleRow("Weather", "Current conditions on Home · Vilnius", "☼", showWeather) { onWeather(!showWeather) } }
                        }
                        else -> {
                            item { SettingsGlassRow("Default launcher", "Amber TV or Google TV", "Change which Home app opens when you press Home", "⌂", onClick = onDefaultLauncher) }
                            item { SettingsGlassRow("Device Settings", "Network · Display · System", "Android preferences", "⚙", onClick = onSystem) }
                        }
                    }
                }
            }
        }
    }
    choiceDialog?.let { choice ->
        SettingsChoiceDialog(choice.title, choice.options, choice.selected, onSelect = { choice.onSelect(it); choiceDialog = null }, onClose = { choiceDialog = null })
    }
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
private fun IconPackPickerDialog(packs: List<InstalledIconPack>, selectedPackage: String, whiconsAvailable: Boolean, onSelect: (String) -> Unit, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.width(560.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xF21A242C))
            .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(28.dp)).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Icon packs", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
            Text("Built-in and locally imported icon packs", color = Color.White.copy(alpha = .62f), fontSize = 14.sp)
            TvSurface(onClick = { onSelect("") }, modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
                colors = ClickableSurfaceDefaults.colors(containerColor = if (selectedPackage.isBlank()) Color(0x553D7890) else Color(0x22FFFFFF), focusedContainerColor = LocalAmberPalette.current.focus)) {
                Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Default app icons", color = Color.White, fontSize = 17.sp)
                    Spacer(Modifier.weight(1f))
                    if (selectedPackage.isBlank()) Text("ACTIVE", color = LocalAmberPalette.current.accent, fontSize = 11.sp)
                }
            }
            TvSurface(onClick = { onSelect(BUILTIN_CLEAR_PACK) }, modifier = Modifier.fillMaxWidth().height(64.dp),
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
                colors = ClickableSurfaceDefaults.colors(containerColor = if (selectedPackage == BUILTIN_CLEAR_PACK) Color(0x553D7890) else Color(0x22FFFFFF), focusedContainerColor = LocalAmberPalette.current.focus)) {
                Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Amber Clear", color = Color.White, fontSize = 17.sp)
                        Text("Built in · every icon without its background", color = Color.White.copy(alpha = .6f), fontSize = 12.sp)
                    }
                    if (selectedPackage == BUILTIN_CLEAR_PACK) Text("ACTIVE", color = LocalAmberPalette.current.accent, fontSize = 11.sp)
                }
            }
            TvSurface(
                onClick = { if (whiconsAvailable) onSelect(BUILTIN_WHICONS_PACK) },
                modifier = Modifier.fillMaxWidth().height(64.dp),
                enabled = whiconsAvailable,
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = if (selectedPackage == BUILTIN_WHICONS_PACK) Color(0x553D7890) else Color(0x22FFFFFF),
                    focusedContainerColor = LocalAmberPalette.current.focus,
                    disabledContainerColor = Color(0x11111111)
                )
            ) {
                Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Whicons · 7,498 white icons", color = Color.White.copy(alpha = if (whiconsAvailable) 1f else .45f), fontSize = 17.sp)
                        Text(
                            if (whiconsAvailable) "Imported locally · no Whicons app required" else "Copy Whicons-Private-Icons.zip to Amber TV app storage",
                            color = Color.White.copy(alpha = .6f),
                            fontSize = 12.sp
                        )
                    }
                    if (selectedPackage == BUILTIN_WHICONS_PACK) Text("ACTIVE", color = LocalAmberPalette.current.accent, fontSize = 11.sp)
                }
            }
            if (packs.isEmpty()) Text("No other compatible icon packs found.", color = Color.White.copy(alpha = .72f), fontSize = 14.sp)
            packs.forEach { pack ->
                TvSurface(onClick = { onSelect(pack.packageName) }, modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
                    colors = ClickableSurfaceDefaults.colors(containerColor = if (selectedPackage == pack.packageName) Color(0x553D7890) else Color(0x22FFFFFF), focusedContainerColor = LocalAmberPalette.current.focus)) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(pack.label, color = Color.White, fontSize = 17.sp)
                        Spacer(Modifier.weight(1f))
                        if (selectedPackage == pack.packageName) Text("ACTIVE", color = LocalAmberPalette.current.accent, fontSize = 11.sp)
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
private fun HomeClock(font: FontFamily, showWeather: Boolean, weather: WeatherInfo?, large: Boolean = false, alignEnd: Boolean = false) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    // Recomposes once per minute and only this small subtree, never the whole Home screen / app list.
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(60_000L - (now.second * 1000L + now.nano / 1_000_000L) + 30L)
        }
    }
    Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(now.format(DateTimeFormatter.ofPattern("H:mm")), color = Color.White, fontSize = if (large) 44.sp else 36.sp, fontWeight = if (large) FontWeight.Medium else FontWeight.Light, fontFamily = font)
        if (showWeather) {
            if (weather != null) WeatherChip(weather)
            else Text("Weather unavailable · retrying", color = Color.White.copy(alpha = .65f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun HomeWallpaper(url: String, kenBurns: Boolean, speed: Float, zoom: Float, paused: () -> Boolean) {
    val context = LocalContext.current
    val request = remember(url) { ImageRequest.Builder(context).data(url).crossfade(450).build() }
    val progress = remember { Animatable(0f) }
    val goingForward = remember { booleanArrayOf(true) }
    // Ken Burns only runs when enabled, and freezes while the Home list is scrolling so the GPU
    // can spend every frame on the list instead of the background.
    LaunchedEffect(kenBurns, speed) {
        if (!kenBurns) { progress.snapTo(0f); return@LaunchedEffect }
        val fullDuration = (45_000f / speed).toInt().coerceIn(20_000, 120_000)
        snapshotFlow { paused() }.collectLatest { isPaused ->
            if (!isPaused) {
                while (true) {
                    val target = if (goingForward[0]) 1f else 0f
                    val distance = abs(target - progress.value)
                    progress.animateTo(target, tween((fullDuration * distance).toInt().coerceAtLeast(1), easing = LinearEasing))
                    goingForward[0] = !goingForward[0]
                }
            }
        }
    }
    AsyncImage(
        model = request, contentDescription = null,
        modifier = Modifier.fillMaxSize().graphicsLayer {
            if (kenBurns) {
                val p = progress.value
                val scale = 1f + (zoom - 1f) * p
                scaleX = scale; scaleY = scale
                translationX = size.width * .006f * p
                translationY = -size.height * .004f * p
            }
        },
        contentScale = ContentScale.Crop
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ListAppEntry(
    app: InstalledTvApp, side: Int, contentMode: Int, iconPosition: Int, iconSize: Int, fontSize: Int,
    iconMode: Int, removeIconBackground: Boolean, font: FontFamily, wiggle: Boolean, isMoving: Boolean,
    itemIndex: Int, onLeftEdge: () -> Unit, onClick: () -> Unit, onLongPress: () -> Unit, onMove: (Int) -> Unit, onFocused: () -> Unit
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

    // The full-width Box is only an alignment rail. The pill itself wraps its content,
    // and its background is drawn on a fixed-height wrapper so it stays vertically centred.
    Box(Modifier.fillMaxWidth(), contentAlignment = if (side == 0) Alignment.CenterStart else Alignment.CenterEnd) {
        Box(
            Modifier.wrapContentWidth().height(rowHeight)
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                    transformOrigin = TransformOrigin(if (side == 0) 0f else 1f, .5f)
                }
                .drawBehind {
                    drawRoundRect(Color.White.copy(alpha = .13f * glow), cornerRadius = androidx.compose.ui.geometry.CornerRadius(28.dp.toPx()))
                }
                .then(if (isMoving) Modifier.border(1.5.dp, accent, shape) else Modifier)
        ) {
            TvSurface(
                onClick = {
                    // OK is handled in onPreviewKeyEvent so a held OK can open the Move/Remove bubble.
                },
                modifier = Modifier.wrapContentWidth().fillMaxHeight()
                    .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() }
                    .onPreviewKeyEvent { event ->
                        val isOkKey = event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter
                        if (isOkKey && event.type == KeyEventType.KeyUp && suppressNextOkKeyUp) {
                            suppressNextOkKeyUp = false
                            true
                        } else if (!isMoving && itemIndex == 0 && !wiggle && event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
                            onLeftEdge(); true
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
                    Modifier.wrapContentWidth().fillMaxHeight().padding(horizontal = 20.dp),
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
                        iconContent()
                        if (showIcon && showText) Spacer(Modifier.width((iconSize * .45f).dp))
                        titleContent()
                    } else {
                        titleContent()
                        if (showIcon && showText) Spacer(Modifier.width((iconSize * .45f).dp))
                        iconContent()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ListAddEntry(side: Int, fontSize: Int, iconSize: Int, onClick: () -> Unit, onFocused: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val focusScale by animateFloatAsState(if (focused) 1.03f else 1f, animationSpec = spring(dampingRatio = .78f, stiffness = 420f), label = "list-add-focus-scale")
    val glow by animateFloatAsState(if (focused) 1f else 0f, animationSpec = tween(170), label = "list-add-focus-glow")
    val rowHeight = maxOf(fontSize * 1.9f, iconSize + 26f).dp

    Box(Modifier.fillMaxWidth(), contentAlignment = if (side == 0) Alignment.CenterStart else Alignment.CenterEnd) {
        Box(
            Modifier.wrapContentWidth().height(rowHeight)
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                    transformOrigin = TransformOrigin(if (side == 0) 0f else 1f, .5f)
                }
                .drawBehind {
                    drawRoundRect(Color.White.copy(alpha = .13f * glow), cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx()))
                }
        ) {
            TvSurface(
                onClick,
                Modifier.wrapContentWidth().fillMaxHeight()
                    .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() },
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(24.dp)),
                colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color.Transparent),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
            ) {
                Row(
                    Modifier.wrapContentWidth().fillMaxHeight().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("+", color = Color.White.copy(alpha = if (focused) .95f else .5f), fontSize = (fontSize * .7f).sp, fontWeight = FontWeight.Light)
                    Spacer(Modifier.width(14.dp))
                    Text("Add app", color = Color.White.copy(alpha = if (focused) .95f else .5f), fontSize = (fontSize * .5f).sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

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
private fun AppDockItem(app: InstalledTvApp, itemIndex: Int, iconMode: Int, removeIconBackground: Boolean, font: FontFamily, wiggle: Boolean, showAppNames: Boolean, isMoving: Boolean, onLongPress: () -> Unit, onRemove: () -> Unit, onClick: () -> Unit, onFocused: () -> Unit, onLeftEdge: () -> Unit, onMove: (Int) -> Unit, liquid: () -> Float, listState: LazyListState) {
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
                } else if (!isMoving && itemIndex == 0 && !wiggle && event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
                    onLeftEdge(); true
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