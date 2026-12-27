package app.cinethos.mobile.explore

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow

@Immutable data class CinethosExplorePalette(
 val background:Color=Color(0xFF0A0C12), val backgroundElevated:Color=Color(0xFF121722),
 val cardSurface:Color=Color(0xFF141824), val surface:Color=Color(0xFF1C2332),
 val accent:Color=Color(0xFFB8A0FF), val neonCore:Color=Color(0xFFC4B0FF),
 val textPrimary:Color=Color(0xFFF4F3F8), val textSecondary:Color=Color(0xFF9298A8),
 val borderSubtle:Color=Color(0xFF232B3E), val groupFormatTitle:Color=Color(0xFF5EEAD4),
 val groupMoodTitle:Color=Color(0xFFFBBF24), val groupGenreTitle:Color=Color(0xFFFDA4AF),
 val matchStrong:Color=Color(0xFF6EE7B7), val matchBalanced:Color=Color(0xFFFCD34D),
 val matchCautious:Color=Color(0xFF93C5FD), val matchExperiment:Color=Color(0xFFFCA5A5)
)
val LocalExplorePalette=staticCompositionLocalOf { CinethosExplorePalette() }

enum class ExploreWatchState(val label:String,val icon:ImageVector) {
 NONE("İzleme Durumu Belirle",Icons.Rounded.Add), WATCHLIST("İzlenecekler",Icons.Rounded.Bookmark),
 WATCHING("İzleniyor",Icons.Rounded.PlayArrow), WATCHED("İzlendi",Icons.Rounded.Check)
}
enum class ExploreFormatFilter(val label:String,val icon:ImageVector) {
 MOVIE("Film",Icons.Rounded.Movie), SERIES("Dizi",Icons.Rounded.LiveTv)
}
enum class ExploreMatchCategory(val label:String) {
 SIGNATURE_MATCH("Tam Zevk İmzası"), STRONG_MATCH("Güçlü Uyum"), BALANCED_OVERLAP("Dengeli Kesişim"),
 CAUTIOUS_EXPLORATION("Temkinli Keşif"), OUT_OF_TASTE_EXPERIMENT("Zevk Dışı Deney");
 companion object { fun fromPercent(v:Int)=when(v.coerceIn(0,100)){in 90..100->SIGNATURE_MATCH;in 75..89->STRONG_MATCH;in 55..74->BALANCED_OVERLAP;in 35..54->CAUTIOUS_EXPLORATION;else->OUT_OF_TASTE_EXPERIMENT} }
}
enum class ExploreListSource { TMDB,CURATED,TOP_GENRE_SLOT }
@Immutable data class ExploreMoodPreset(val id:String,val label:String,val targetGenres:Set<String>)
@Immutable data class ExploreMediaItem(
 val id:String,val title:String,val format:ExploreFormatFilter,val year:String,val primaryGenre:String,
 val genres:List<String>,val moods:Set<String>,val tmdbRating:String,val posterTop:Color,val posterBottom:Color,
 val posterUrl:String?=null,val tasteMatchPercent:Int?=null,val isPartOfCollection:Boolean=false
){ val compactGenresText get()=genres.distinct().take(2).joinToString(", ").ifEmpty{primaryGenre} }
@Immutable data class ExploreCuratedShelf(val id:String,val title:String,val source:ExploreListSource,val rankSlot:Int?=null,val items:List<ExploreMediaItem>)
@Immutable data class ExploreUiState(
 val selectedFormats:Set<ExploreFormatFilter> = emptySet(),val selectedMoodIds:Set<String> = emptySet(),
 val selectedGenres:Set<String> = emptySet(),val watchStatuses:Map<String,ExploreWatchState> = emptyMap(),
 val filteredPersonalItems:List<ExploreMediaItem> = emptyList(),val allShelves:List<ExploreCuratedShelf> = emptyList(),val filteredShelves:List<ExploreCuratedShelf> = emptyList(),
 val activeFilterCount:Int=0,val isLoading:Boolean=false,val errorMessage:String?=null
)
data class ExploreFilterActions(
 val selectAllFormats:()->Unit={},val toggleFormat:(ExploreFormatFilter)->Unit={},
 val selectAllMoods:()->Unit={},val toggleMood:(String)->Unit={},
 val selectAllGenres:()->Unit={},val toggleGenre:(String)->Unit={},val clearAll:()->Unit={}
)
data class ExploreItemActions(
 val onMediaClick:(String)->Unit={},val onStatusChange:(String,ExploreWatchState)->Unit={_,_->},
 val onMoreClick:(ExploreCuratedShelf)->Unit={},val onNavigateToTaste:()->Unit={},val onRetry:()->Unit={}
)
