package app.cinethos.mobile.explore

import app.cinethos.mobile.CinethosAsyncImage
import app.cinethos.mobile.CinethosStatusKind
import app.cinethos.mobile.CinethosStatusPanel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable fun CinethosExploreRoute(
 onMediaClick:(String)->Unit={},onMoreClick:(String)->Unit={},onNavigateToTaste:()->Unit={},
 modifier:Modifier=Modifier,vm:CinethosExploreViewModel=viewModel()
){
 val s by vm.uiState.collectAsStateWithLifecycle()
 CinethosExploreScreen(s,vm.moods(),vm.genres(),
  ExploreFilterActions(vm::selectAllFormats,vm::toggleFormat,vm::selectAllMoods,vm::toggleMood,vm::selectAllGenres,vm::toggleGenre,vm::clearAllFilters),
  ExploreItemActions(onMediaClick,vm::updateItemWatchState,onMoreClick,onNavigateToTaste,vm::retry),modifier)
}
@Composable fun CinethosExploreScreen(
 state:ExploreUiState,moods:List<ExploreMoodPreset>,genres:List<String>,
 filters:ExploreFilterActions=ExploreFilterActions(),actions:ExploreItemActions=ExploreItemActions(),modifier:Modifier=Modifier
){
 val p=LocalExplorePalette.current
 Column(modifier.fillMaxSize().background(p.background)){
  var expanded by remember{mutableStateOf<String?>(null)}
  LazyRow(Modifier.fillMaxWidth().padding(vertical=10.dp),contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
   item{Icon(Icons.Rounded.FilterList,"Filtreler",tint=p.accent,modifier=Modifier.padding(8.dp))}
   item{FilterPill("FORMAT",if(state.selectedFormats.isEmpty())"Tümü" else state.selectedFormats.joinToString{it.label},p.groupFormatTitle,state.selectedFormats.isNotEmpty()){expanded=if(expanded=="f")null else "f"}
    DropdownMenu(expanded=="f",{expanded=null},containerColor=p.surface){FilterChoice("Tümü",state.selectedFormats.isEmpty()){filters.selectAllFormats();expanded=null};ExploreFormatFilter.entries.forEach{v->FilterChoice(v.label,v in state.selectedFormats){filters.toggleFormat(v);expanded=null}}}}
   item{FilterPill("RUH HÂLİ",if(state.selectedMoodIds.isEmpty())"Tümü" else "${state.selectedMoodIds.size} seçili",p.groupMoodTitle,state.selectedMoodIds.isNotEmpty()){expanded=if(expanded=="m")null else "m"}
    DropdownMenu(expanded=="m",{expanded=null},containerColor=p.surface){FilterChoice("Tümü",state.selectedMoodIds.isEmpty()){filters.selectAllMoods();expanded=null};moods.forEach{v->FilterChoice(v.label,v.id in state.selectedMoodIds){filters.toggleMood(v.id);expanded=null}}}}
   item{FilterPill("TÜR",if(state.selectedGenres.isEmpty())"Tümü" else "${state.selectedGenres.size} seçili",p.groupGenreTitle,state.selectedGenres.isNotEmpty()){expanded=if(expanded=="g")null else "g"}
    DropdownMenu(expanded=="g",{expanded=null},containerColor=p.surface){FilterChoice("Tümü",state.selectedGenres.isEmpty()){filters.selectAllGenres();expanded=null};genres.forEach{v->FilterChoice(v,v in state.selectedGenres){filters.toggleGenre(v);expanded=null}}}}
   if(state.activeFilterCount>0)item{Text("Temizle (${state.activeFilterCount})",Modifier.clip(RoundedCornerShape(10.dp)).clickable{filters.clearAll()}.background(p.cardSurface).padding(10.dp),color=p.accent,fontSize=12.sp)}
  }
  HorizontalDivider(color=p.borderSubtle)
  when{
   state.isLoading->CinethosStatusPanel(CinethosStatusKind.LOADING,"Keşif akışı hazırlanıyor","Sana uygun raflar ve yapımlar yükleniyor.",Modifier.fillMaxWidth().padding(20.dp))
   state.errorMessage!=null->CinethosStatusPanel(CinethosStatusKind.ERROR,"Keşif akışı yüklenemedi",state.errorMessage,Modifier.fillMaxWidth().padding(20.dp),"Yeniden Dene",actions.onRetry)
   state.filteredPersonalItems.isEmpty()&&state.filteredShelves.isEmpty()->CinethosStatusPanel(CinethosStatusKind.EMPTY,"Burada henüz bir şey yok","Farklı bir format, ruh hâli veya tür seçebilir ya da filtreleri sıfırlayabilirsin.",Modifier.fillMaxWidth().padding(20.dp),"Filtreleri Temizle",filters.clearAll)
   else->LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(top=12.dp,bottom=28.dp)){
    item{ExploreSectionHeader("Sana Özel Keşif",actions.onNavigateToTaste);Spacer(Modifier.height(10.dp))
     if(state.filteredPersonalItems.isEmpty())Text("Kişisel önerilerde bu filtreye uyan içerik yok, aşağıdaki raflara göz atabilirsin.",Modifier.padding(horizontal=16.dp),color=p.textSecondary,fontSize=12.sp)
     else LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){items(state.filteredPersonalItems,key={"personal_${it.id}"}){v->ExplorePoster(v,state.watchStatuses[v.id]?:ExploreWatchState.NONE,{actions.onMediaClick(v.id)},{actions.onStatusChange(v.id,it)})}}
    }
    items(state.filteredShelves,key = { it.id }){shelf->Spacer(Modifier.height(24.dp));ExploreSectionHeader(shelf.title){actions.onMoreClick(shelf.id)};Spacer(Modifier.height(10.dp))
     LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){items(shelf.items,key = { "${shelf.id}_${it.id}" }){v->ExplorePoster(v,state.watchStatuses[v.id]?:ExploreWatchState.NONE,{actions.onMediaClick(v.id)},{actions.onStatusChange(v.id,it)})}}
    }
   }
  }
 }
}
@Composable private fun FilterPill(title:String,value:String,color:Color,active:Boolean,onClick:()->Unit){
 val p=LocalExplorePalette.current
 Row(Modifier.clip(RoundedCornerShape(12.dp)).background(if(active)p.accent.copy(.16f) else p.cardSurface).border(1.dp,if(active)p.accent else p.borderSubtle,RoundedCornerShape(12.dp)).clickable(onClick=onClick).padding(horizontal=10.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
  Text(title,color=color,fontSize=11.sp,fontWeight=FontWeight.ExtraBold,maxLines=1);Text(value,color=p.textPrimary,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis);Icon(Icons.Rounded.KeyboardArrowDown,null,tint=p.textSecondary,modifier=Modifier.size(16.dp))
 }
}
@Composable private fun FilterChoice(label:String,selected:Boolean,onClick:()->Unit){
 val p=LocalExplorePalette.current
 DropdownMenuItem(text={Text(label,color=if(selected)p.neonCore else p.textPrimary,fontSize=13.sp,fontWeight=if(selected)FontWeight.Bold else FontWeight.Normal)},onClick=onClick)
}
@Composable private fun ExploreSectionHeader(title:String,onClick:()->Unit){
 val p=LocalExplorePalette.current
 Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
  Text(title,color=p.textPrimary,fontSize=18.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
  Text("Tümünü Gör  ›",Modifier.clickable(onClick=onClick).padding(6.dp),color=p.accent,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
 }
}
@Composable private fun ExplorePoster(item:ExploreMediaItem,status:ExploreWatchState,onClick:()->Unit,onStatus:(ExploreWatchState)->Unit){
 val p=LocalExplorePalette.current
 var menu by remember{mutableStateOf(false)}
 val matchColor=when(item.tasteMatchPercent?.let(ExploreMatchCategory::fromPercent)){
  ExploreMatchCategory.SIGNATURE_MATCH,ExploreMatchCategory.STRONG_MATCH->p.matchStrong
  ExploreMatchCategory.BALANCED_OVERLAP->p.matchBalanced
  ExploreMatchCategory.CAUTIOUS_EXPLORATION->p.matchCautious
  ExploreMatchCategory.OUT_OF_TASTE_EXPERIMENT->p.matchExperiment
  null->p.accent
 }
 Column(Modifier.width(140.dp).clip(RoundedCornerShape(14.dp)).background(p.cardSurface).border(1.dp,p.borderSubtle,RoundedCornerShape(14.dp)).clickable(onClick=onClick).padding(6.dp)){
  Box(Modifier.fillMaxWidth().height(192.dp).clip(RoundedCornerShape(10.dp)).background(Brush.verticalGradient(listOf(item.posterTop,item.posterBottom)))){
   CinethosAsyncImage(item.posterUrl,item.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop,fallbackTitle=item.title,fallbackTop=item.posterTop,fallbackBottom=item.posterBottom)
   Row(Modifier.align(Alignment.TopStart).fillMaxWidth().padding(6.dp),horizontalArrangement=Arrangement.SpaceBetween){
    item.tasteMatchPercent?.let{Text("%$it",Modifier.background(p.background.copy(.88f),RoundedCornerShape(6.dp)).padding(horizontal=6.dp,vertical=2.dp),color=matchColor,fontSize=11.sp,fontWeight=FontWeight.Bold)}
    if(item.tmdbRating.isNotBlank())Text("★ ${item.tmdbRating}",Modifier.background(p.background.copy(.88f),RoundedCornerShape(6.dp)).padding(horizontal=6.dp,vertical=2.dp),color=p.matchBalanced,fontSize=11.sp)
   }
   Row(Modifier.align(Alignment.BottomStart).padding(6.dp).background(p.background.copy(.88f),RoundedCornerShape(8.dp)).padding(6.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)){
    Text(if(item.format==ExploreFormatFilter.MOVIE)"▣" else "▤",color=p.textPrimary,fontSize=12.sp);if(item.isPartOfCollection)Icon(Icons.Rounded.Layers,null,tint=p.accent,modifier=Modifier.size(14.dp))
   }
   Box(Modifier.align(Alignment.BottomEnd).padding(6.dp)){
    Box(Modifier.size(30.dp).clip(CircleShape).background(p.background.copy(.9f)).border(1.dp,Color.White.copy(.18f),CircleShape).clickable{menu=true},contentAlignment=Alignment.Center){Icon(status.icon,null,tint=if(status==ExploreWatchState.NONE)p.textPrimary else p.accent,modifier=Modifier.size(16.dp))}
    DropdownMenu(menu,{menu=false},containerColor=p.surface){ExploreWatchState.entries.filter{it!=ExploreWatchState.NONE}.forEach{v->DropdownMenuItem(text={Text(v.label)},onClick={onStatus(v);menu=false})};DropdownMenuItem(text={Text("Durumu Temizle")},enabled=status!=ExploreWatchState.NONE,onClick={onStatus(ExploreWatchState.NONE);menu=false})}
   }
  }
  Spacer(Modifier.height(8.dp));Text(item.title,color=p.textPrimary,fontSize=13.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
  Text("${item.year} • ${item.compactGenresText}",color=p.textSecondary,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
 }
}
@Composable private fun ExploreStatus(message:String,title:String,error:Boolean,onAction:()->Unit){
 val p=LocalExplorePalette.current
 Column(Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(16.dp)).background(p.cardSurface).border(1.dp,p.borderSubtle,RoundedCornerShape(16.dp)).padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
  Icon(if(error)Icons.Rounded.ErrorOutline else Icons.Rounded.SearchOff,null,tint=if(error)p.matchExperiment else p.accent,modifier=Modifier.size(36.dp))
  Text(title,color=p.textPrimary,fontSize=15.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center);Text(message,color=p.textSecondary,fontSize=12.sp,textAlign=TextAlign.Center)
  Text(if(error)"Yeniden Dene" else "Tümünü Gör (Filtreleri Temizle)",Modifier.clip(RoundedCornerShape(10.dp)).background(p.accent.copy(.18f)).clickable(onClick=onAction).padding(12.dp),color=p.accent,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
 }
}
