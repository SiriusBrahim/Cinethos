package app.cinethos.mobile.explore

import app.cinethos.mobile.R
import androidx.compose.ui.res.stringResource
import app.cinethos.mobile.CinethosSpacing
import app.cinethos.mobile.CinethosShapes
import app.cinethos.mobile.CinethosTypography
import app.cinethos.mobile.CinethosAsyncImage
import app.cinethos.mobile.CinethosStatusKind
import app.cinethos.mobile.CinethosStatusPanel
import app.cinethos.mobile.CinethosPosterCard
import app.cinethos.mobile.StandardPosterCardUiModel
import app.cinethos.mobile.DetailWatchState
import app.cinethos.mobile.CinethosSharedMediaStateBridge

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosResponsiveRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable fun CinethosExploreRoute(
 onMediaClick:(String)->Unit={},onMoreClick:(ExploreCuratedShelf)->Unit={},onNavigateToTaste:()->Unit={},
 modifier:Modifier=Modifier,vm:CinethosExploreViewModel=viewModel()
){
 val s by vm.uiState.collectAsStateWithLifecycle()
 val sharedWatchStates by CinethosSharedMediaStateBridge.watchStates.collectAsStateWithLifecycle()
 val itemsById = remember(s.allShelves, s.filteredPersonalItems) {
  (s.allShelves.flatMap { it.items } + s.filteredPersonalItems).distinctBy { it.id }.associateBy { it.id }
 }
 val synchronizedState = remember(s, sharedWatchStates) {
  val sharedById = itemsById.mapNotNull { (id, item) ->
   sharedWatchStates[item.title]?.let { id to ExploreWatchState.valueOf(it.name) }
  }.toMap()
  s.copy(watchStatuses = s.watchStatuses + sharedById)
 }
 CinethosExploreScreen(synchronizedState,vm.moods(),vm.genres(),
  ExploreFilterActions(vm::selectAllFormats,vm::toggleFormat,vm::selectAllMoods,vm::toggleMood,vm::selectAllGenres,vm::toggleGenre,vm::clearAllFilters),
  ExploreItemActions(
   onMediaClick,
   { id, status ->
    vm.updateItemWatchState(id, status)
    itemsById[id]?.let { item ->
     CinethosSharedMediaStateBridge.onWatchStateChanged(item.title, DetailWatchState.valueOf(status.name))
    }
   },
   onMoreClick,onNavigateToTaste,vm::retry
  ),modifier)
}
@Composable fun CinethosExploreScreen(
 state:ExploreUiState,moods:List<ExploreMoodPreset>,genres:List<String>,
 filters:ExploreFilterActions=ExploreFilterActions(),actions:ExploreItemActions=ExploreItemActions(),modifier:Modifier=Modifier
){
 val p=LocalExplorePalette.current
 CinethosResponsiveRoot(modifier = modifier.background(p.background).testTag("screen-explore"), maxContentWidth = CinethosLayout.MaxContentWidth) { _ ->
 Column(Modifier.fillMaxSize()){
  var expanded by remember{mutableStateOf<String?>(null)}
  LazyRow(Modifier.fillMaxWidth().padding(vertical=10.dp),contentPadding=PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
   item{Icon(Icons.Rounded.FilterList,stringResource(R.string.a11y_filters),tint=p.accent,modifier=Modifier.padding(8.dp))}
   item{FilterPill("FORMAT",if(state.selectedFormats.isEmpty())"Tümü" else state.selectedFormats.joinToString{it.label},p.groupFormatTitle,state.selectedFormats.isNotEmpty()){expanded=if(expanded=="f")null else "f"}
    DropdownMenu(expanded=="f",{expanded=null},containerColor=p.surface){FilterChoice("Tümü",state.selectedFormats.isEmpty()){filters.selectAllFormats()};ExploreFormatFilter.entries.forEach{v->FilterChoice(v.label,v in state.selectedFormats){filters.toggleFormat(v)}};FilterChoice("Uygula",false){expanded=null}}}
   item{FilterPill("RUH HÂLİ",if(state.selectedMoodIds.isEmpty())"Tümü" else "${state.selectedMoodIds.size} seçili",p.groupMoodTitle,state.selectedMoodIds.isNotEmpty()){expanded=if(expanded=="m")null else "m"}
    DropdownMenu(expanded=="m",{expanded=null},containerColor=p.surface){FilterChoice("Tümü",state.selectedMoodIds.isEmpty()){filters.selectAllMoods()};moods.forEach{v->FilterChoice(v.label,v.id in state.selectedMoodIds){filters.toggleMood(v.id)}};FilterChoice("Uygula",false){expanded=null}}}
   item{FilterPill("TÜR",if(state.selectedGenres.isEmpty())"Tümü" else "${state.selectedGenres.size} seçili",p.groupGenreTitle,state.selectedGenres.isNotEmpty()){expanded=if(expanded=="g")null else "g"}
    DropdownMenu(expanded=="g",{expanded=null},containerColor=p.surface){FilterChoice("Tümü",state.selectedGenres.isEmpty()){filters.selectAllGenres()};genres.forEach{v->FilterChoice(v,v in state.selectedGenres){filters.toggleGenre(v)}};FilterChoice("Uygula",false){expanded=null}}}
   if(state.activeFilterCount>0)item{Box(Modifier.sizeIn(minWidth=48.dp,minHeight=48.dp).clip(CinethosShapes.SmallCard).clickable(role = Role.Button){filters.clearAll()}.background(p.cardSurface),contentAlignment=Alignment.Center){Text("Temizle (${state.activeFilterCount})",Modifier.padding(horizontal=12.dp),color=p.accent,style = CinethosTypography.LabelMedium)}}
  }
  HorizontalDivider(color=p.borderSubtle)
  when{
   state.isLoading->CinethosStatusPanel(CinethosStatusKind.LOADING,"Keşif akışı hazırlanıyor","Sana uygun raflar ve yapımlar yükleniyor.",Modifier.fillMaxWidth().padding(CinethosSpacing.Xl))
   state.errorMessage!=null->CinethosStatusPanel(CinethosStatusKind.ERROR,"Keşif akışı yüklenemedi",state.errorMessage,Modifier.fillMaxWidth().padding(CinethosSpacing.Xl),"Yeniden Dene",actions.onRetry)
   state.filteredPersonalItems.isEmpty()&&state.filteredShelves.isEmpty()->CinethosStatusPanel(CinethosStatusKind.EMPTY,"Burada henüz bir şey yok","Farklı bir format, ruh hâli veya tür seçebilir ya da filtreleri sıfırlayabilirsin.",Modifier.fillMaxWidth().padding(CinethosSpacing.Xl),"Filtreleri Temizle",filters.clearAll)
   else->LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(top=12.dp,bottom=28.dp)){
    item{ExploreSectionHeader("Sana Özel Keşif"){state.allShelves.firstOrNull{it.id=="personal_recommendations"}?.let(actions.onMoreClick)};Spacer(Modifier.height(10.dp))
     if(state.filteredPersonalItems.isEmpty())Text("Kişisel önerilerde bu filtreye uyan içerik yok, aşağıdaki raflara göz atabilirsin.",Modifier.padding(horizontal = CinethosSpacing.ScreenHorizontal),color=p.textSecondary,style = CinethosTypography.LabelMedium)
     else LazyRow(contentPadding=PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),horizontalArrangement=Arrangement.spacedBy(10.dp)){items(state.filteredPersonalItems,key={"personal_${it.id}"}){v->ExplorePoster(v,state.watchStatuses[v.id]?:ExploreWatchState.NONE,{actions.onMediaClick(v.title)},{actions.onStatusChange(v.id,it)})}}
    }
    items(state.filteredShelves,key = { it.id }){shelf->Spacer(Modifier.height(24.dp));ExploreSectionHeader(shelf.title){state.allShelves.firstOrNull{it.id==shelf.id}?.let(actions.onMoreClick)};Spacer(Modifier.height(10.dp))
     LazyRow(contentPadding=PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),horizontalArrangement=Arrangement.spacedBy(10.dp)){items(shelf.items,key = { "${shelf.id}_${it.id}" }){v->ExplorePoster(v,state.watchStatuses[v.id]?:ExploreWatchState.NONE,{actions.onMediaClick(v.title)},{actions.onStatusChange(v.id,it)})}}
    }
   }
  }
 }
 }
}
@Composable private fun FilterPill(title:String,value:String,color:Color,active:Boolean,onClick:()->Unit){
 val p=LocalExplorePalette.current
 Row(Modifier.sizeIn(minWidth=48.dp,minHeight=48.dp).clip(CinethosShapes.SmallCard).background(if(active)p.accent.copy(.16f) else p.cardSurface).border(1.dp,if(active)p.accent else p.borderSubtle,CinethosShapes.SmallCard).clickable(role = Role.Button, onClick=onClick).padding(horizontal=10.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
  Text(title,color=color,style = CinethosTypography.Caption,fontWeight=FontWeight.ExtraBold);Text(value,color=p.textPrimary,style = CinethosTypography.LabelMedium);Icon(Icons.Rounded.KeyboardArrowDown,null,tint=p.textSecondary,modifier=Modifier.size(16.dp))
 }
}
@Composable private fun FilterChoice(label:String,selected:Boolean,onClick:()->Unit){
 val p=LocalExplorePalette.current
 DropdownMenuItem(text={Text(label,color=if(selected)p.neonCore else p.textPrimary,style=CinethosTypography.BodyMedium,fontWeight=if(selected)FontWeight.Bold else FontWeight.Normal)},onClick=onClick)
}
@Composable private fun ExploreSectionHeader(title:String,onClick:()->Unit){
 val p=LocalExplorePalette.current
 Row(Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
  Text(title,color=p.textPrimary,style=CinethosTypography.SectionTitle,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
  Box(Modifier.sizeIn(minWidth=48.dp,minHeight=48.dp).clickable(role = Role.Button,onClick=onClick),contentAlignment=Alignment.Center){Text("Tümünü Gör  ›",Modifier.padding(horizontal=6.dp),color=p.accent,style = CinethosTypography.LabelMedium,fontWeight=FontWeight.SemiBold)}
 }
}
@Composable private fun ExplorePoster(item: ExploreMediaItem, status: ExploreWatchState, onClick: () -> Unit, onStatus: (ExploreWatchState) -> Unit) {
 CinethosPosterCard(
  item = StandardPosterCardUiModel(
   title = item.title,
   meta = item.year.toString() + " • " + item.compactGenresText,
   tmdbRating = item.tmdbRating,
   posterUrl = item.posterUrl,
   posterTop = item.posterTop,
   posterBottom = item.posterBottom,
   tasteMatchPercent = item.tasteMatchPercent,
   isSampleMatchPercent = true,
   status = DetailWatchState.valueOf(status.name),
   contextLabel = (if (item.format == ExploreFormatFilter.MOVIE) "Film" else "Dizi") + if (item.isPartOfCollection) " • Evren" else ""
  ),
  onClick = onClick,
  onStatusChange = { onStatus(ExploreWatchState.valueOf(it.name)) }
 )
}

@Composable private fun ExploreStatus(message:String,title:String,error:Boolean,onAction:()->Unit){
 val p=LocalExplorePalette.current
 Column(Modifier.fillMaxWidth().padding(CinethosSpacing.CardPadding).clip(CinethosShapes.Large).background(p.cardSurface).border(1.dp,p.borderSubtle,CinethosShapes.Large).padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
  Icon(if(error)Icons.Rounded.ErrorOutline else Icons.Rounded.SearchOff,null,tint=if(error)p.matchExperiment else p.accent,modifier=Modifier.size(36.dp))
  Text(title,color=p.textPrimary,style=CinethosTypography.CardTitle,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center);Text(message,color=p.textSecondary,style = CinethosTypography.LabelMedium,textAlign=TextAlign.Center)
  Text(if(error)"Yeniden Dene" else "Tümünü Gör (Filtreleri Temizle)",Modifier.sizeIn(minWidth=48.dp,minHeight=48.dp).clip(CinethosShapes.Button).background(p.accent.copy(.18f)).clickable(role = Role.Button,onClick=onAction).padding(12.dp),color=p.accent,style = CinethosTypography.LabelMedium,fontWeight=FontWeight.SemiBold)
 }
}


@Composable
fun ExploreShelfListScreen(
    shelf: ExploreCuratedShelf,
    onMediaClick: (String) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalExplorePalette.current
    var localWatchStatuses by remember(shelf.id) { mutableStateOf<Map<String, ExploreWatchState>>(emptyMap()) }
    CinethosResponsiveRoot(modifier = modifier.background(palette.background).testTag("screen-explore-shelf"), maxContentWidth = CinethosLayout.MaxContentWidth) { _ ->
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = CinethosLayout.GridMinCellWidth),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(shelf.title, color = palette.textPrimary, style = CinethosTypography.TitleLarge)
                Text("Bu seçki için bir araya getirilen ${shelf.items.size} yapım.", color = palette.textSecondary, style = CinethosTypography.LabelMedium)
            }
        }
        items(shelf.items, key = { "shelf_${shelf.id}_${it.id}" }) { item ->
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                ExplorePoster(item, localWatchStatuses[item.id] ?: ExploreWatchState.NONE, { onMediaClick(item.title) }, { next -> localWatchStatuses = if (next == ExploreWatchState.NONE) localWatchStatuses - item.id else localWatchStatuses + (item.id to next) })
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                Row(
                    Modifier.clip(CinethosShapes.Large)
                        .background(Brush.horizontalGradient(listOf(palette.accent.copy(alpha = 0.24f), palette.neonCore.copy(alpha = 0.12f))))
                        .border(1.dp, palette.accent.copy(alpha = 0.55f), CinethosShapes.Large)
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(role = Role.Button, onClick = onMore)
                        .padding(horizontal = 24.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Daha Fazlası", color = palette.neonCore, style = CinethosTypography.LabelLarge, fontWeight = FontWeight.Bold)
                    Text("→", color = palette.neonCore, style = CinethosTypography.CardTitle, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    }
}
