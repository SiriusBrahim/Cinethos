package app.cinethos.mobile.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Alt gezinme / raf hedefleri. Sıra HTML mobil dock'unu izler: en sık
 * kullanılan üç bölüm + profil, kalan her şey "Daha Fazla" hub'ında.
 */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Ana Sayfa", Icons.Filled.Home),
    DISCOVER("discover", "Keşfet", Icons.Filled.Search),
    LIBRARY("library", "Kütüphane", Icons.Filled.Favorite),
    PROFILE("profile", "Profil", Icons.Filled.Person),
    MORE("more", "Daha Fazla", Icons.Filled.MoreVert)
}

object Routes {
    const val HOME = "home"
    const val DISCOVER = "discover"
    const val LIBRARY = "library"
    const val PROFILE = "profile"
    const val MORE = "more"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"
    const val DETAIL = "detail/{mediaType}/{mediaId}"
    const val DETAIL_ARG_TYPE = "mediaType"
    const val DETAIL_ARG_ID = "mediaId"

    fun detail(mediaType: String, mediaId: String): String =
        "detail/${encodeSegment(mediaType)}/${encodeSegment(mediaId)}"

    /**
     * Path-segment encoding. [java.net.URLEncoder] is form encoding, so it turns
     * spaces into "+" which navigation treats literally; percent-encode it back.
     */
    private fun encodeSegment(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    fun isTopLevel(route: String?): Boolean =
        TopLevelDestination.entries.any { it.route == route }
}
