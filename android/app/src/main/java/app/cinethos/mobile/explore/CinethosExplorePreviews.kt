package app.cinethos.mobile.explore

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.tooling.preview.Preview

@Composable private fun ExplorePreviewTheme(content:@Composable ()->Unit){
 val p=CinethosExplorePalette()
 CompositionLocalProvider(LocalExplorePalette provides p){
  MaterialTheme(colorScheme=darkColorScheme(primary=p.accent,background=p.background,surface=p.backgroundElevated,onBackground=p.textPrimary,onSurface=p.textPrimary),content=content)
 }
}
@Preview(name="Keşfet • Varsayılan",widthDp=412,heightDp=915,showBackground=true)
@Composable private fun ExploreDefaultPreview(){
 ExplorePreviewTheme { CinethosExploreRoute(vm=androidx.lifecycle.viewmodel.compose.viewModel()) }
}
@Preview(name="Keşfet • Yükleniyor",widthDp=412,heightDp=915,showBackground=true)
@Composable private fun ExploreLoadingPreview(){
 ExplorePreviewTheme { CinethosExploreScreen(ExploreUiState(isLoading=true),SampleExploreDataSource().moods(),SampleExploreDataSource().genres()) }
}
@Preview(name="Keşfet • Hata",widthDp=412,heightDp=915,showBackground=true)
@Composable private fun ExploreErrorPreview(){
 ExplorePreviewTheme { CinethosExploreScreen(ExploreUiState(errorMessage="Keşif akışı yüklenemedi."),SampleExploreDataSource().moods(),SampleExploreDataSource().genres()) }
}
@Preview(name="Keşfet • Boş",widthDp=412,heightDp=915,showBackground=true)
@Composable private fun ExploreEmptyPreview(){
 ExplorePreviewTheme { CinethosExploreScreen(ExploreUiState(selectedGenres=setOf("Aksiyon"),filteredPersonalItems=emptyList(),filteredShelves=emptyList()),SampleExploreDataSource().moods(),SampleExploreDataSource().genres()) }
}
