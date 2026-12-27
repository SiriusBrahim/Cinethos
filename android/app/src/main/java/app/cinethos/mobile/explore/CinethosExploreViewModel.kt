package app.cinethos.mobile.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CinethosExploreViewModel(private val repository:ExploreRepository=SampleExploreDataSource()):ViewModel(){
 private val _uiState=MutableStateFlow(ExploreUiState(isLoading=true))
 val uiState=_uiState.asStateFlow()
 fun moods()=repository.moods()
 fun genres()=repository.genres()
 private var personal=listOf<ExploreMediaItem>()
 private var shelves=listOf<ExploreCuratedShelf>()
 private var topGenres=listOf("Bilim Kurgu","Dram","Gizem")
 init{retry()}
 private fun matches(item:ExploreMediaItem,s:ExploreUiState):Boolean{
  val f=s.selectedFormats.isEmpty()||item.format in s.selectedFormats
  val m=s.selectedMoodIds.isEmpty()||s.selectedMoodIds.any{id->id in item.moods||repository.moods().find{it.id==id}?.targetGenres?.any{it in item.genres}==true}
  val g=s.selectedGenres.isEmpty()||s.selectedGenres.any{it==item.primaryGenre||it in item.genres}
  return f&&m&&g
 }
 private fun publish(s:ExploreUiState){_uiState.value=s.copy(
  filteredPersonalItems=personal.filter{matches(it,s)}.sortedByDescending{it.tasteMatchPercent?:-1},
  allShelves=listOf(ExploreCuratedShelf(\"personal_recommendations\",\"Sana Özel Keşif\",ExploreListSource.CURATED,items=(personal+shelves.flatMap{it.items}).distinctBy{it.id}.take(20)))+shelves,
  filteredShelves=shelves.mapNotNull{sh->sh.copy(items=sh.items.filter{matches(it,s)}).takeIf{it.items.isNotEmpty()}},
  activeFilterCount=s.selectedFormats.size+s.selectedMoodIds.size+s.selectedGenres.size)}
 private fun change(block:(ExploreUiState)->ExploreUiState){val next=block(_uiState.value);publish(next)}
 fun selectAllFormats()=change{it.copy(selectedFormats=emptySet())}
 fun toggleFormat(v:ExploreFormatFilter)=change{val n=if(v in it.selectedFormats)it.selectedFormats-v else it.selectedFormats+v;it.copy(selectedFormats=if(n.size==ExploreFormatFilter.entries.size)emptySet() else n)}
 fun selectAllMoods()=change{it.copy(selectedMoodIds=emptySet())}
 fun toggleMood(v:String)=change{val n=if(v in it.selectedMoodIds)it.selectedMoodIds-v else it.selectedMoodIds+v;it.copy(selectedMoodIds=if(n.size==repository.moods().size)emptySet() else n)}
 fun selectAllGenres()=change{it.copy(selectedGenres=emptySet())}
 fun toggleGenre(v:String)=change{val n=if(v in it.selectedGenres)it.selectedGenres-v else it.selectedGenres+v;it.copy(selectedGenres=if(n.size==repository.genres().size)emptySet() else n)}
 fun clearAllFilters()=change{it.copy(selectedFormats=emptySet(),selectedMoodIds=emptySet(),selectedGenres=emptySet())}
 fun updateItemWatchState(id:String,v:ExploreWatchState)=change{it.copy(watchStatuses=if(v==ExploreWatchState.NONE)it.watchStatuses-id else it.watchStatuses+(id to v))}
 fun updateTopGenres(values:List<String>){topGenres=values.take(3);retry()}
 fun retry(){viewModelScope.launch{_uiState.update{it.copy(isLoading=true,errorMessage=null)}
  runCatching{personal=repository.loadPersonalItems();shelves=repository.loadShelves(topGenres);publish(_uiState.value.copy(isLoading=false,errorMessage=null))}
   .onFailure { error -> _uiState.update { state -> state.copy(isLoading=false,errorMessage=error.message ?: "Keşif akışı yüklenemedi.") } }
 }}
}
