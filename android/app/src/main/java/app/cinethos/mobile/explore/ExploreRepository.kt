package app.cinethos.mobile.explore

import androidx.compose.ui.graphics.Color

interface ExploreRepository {
 suspend fun loadPersonalItems():List<ExploreMediaItem>
 suspend fun loadShelves(topGenres:List<String>):List<ExploreCuratedShelf>
 fun moods():List<ExploreMoodPreset>
 fun genres():List<String>
}

/** Geçici tasarım verisi. Gerçek TMDB ve kullanıcı profili bağlantısı bu arayüzün arkasına eklenecek. */
class SampleExploreDataSource:ExploreRepository {
 private val moodData=listOf(
  ExploreMoodPreset("atmospheric","Atmosferik & Derin",setOf("Bilim Kurgu","Gizem","Dram")),
  ExploreMoodPreset("mind_bending","Zihin Açıcı",setOf("Bilim Kurgu","Gizem","Gerilim")),
  ExploreMoodPreset("high_tension","Tempolu & Gerilimli",setOf("Gerilim","Aksiyon","Gizem")),
  ExploreMoodPreset("fresh_detour","Farklı Bir Rota",setOf("Dram","Aksiyon"))
 )
 private val genreData=listOf("Bilim Kurgu","Dram","Gizem","Gerilim","Aksiyon")
 private fun m(id:String,title:String,format:ExploreFormatFilter,year:String,genre:String,genres:List<String>,moods:Set<String>,rating:String,top:Long,bottom:Long,match:Int,collection:Boolean=false)=
  ExploreMediaItem(id,title,format,year,genre,genres,moods,rating,Color(top),Color(bottom),tasteMatchPercent=match,isPartOfCollection=collection)
 private val personal=listOf(
  m("tmdb_693134","Dune: Part Two",ExploreFormatFilter.MOVIE,"2024","Bilim Kurgu",listOf("Bilim Kurgu","Dram","Aksiyon"),setOf("atmospheric","high_tension"),"8.2",0xFFD97706,0xFF451A03,96,true),
  m("tmdb_70523","Dark",ExploreFormatFilter.SERIES,"2017","Gizem",listOf("Gizem","Bilim Kurgu","Dram"),setOf("atmospheric","mind_bending"),"8.7",0xFF4C1D95,0xFF0F172A,91),
  m("tmdb_335984","Blade Runner 2049",ExploreFormatFilter.MOVIE,"2017","Bilim Kurgu",listOf("Bilim Kurgu","Dram","Gizem"),setOf("atmospheric","mind_bending"),"7.6",0xFFEA580C,0xFF0F766E,84,true),
  m("tmdb_329865","Arrival",ExploreFormatFilter.MOVIE,"2016","Bilim Kurgu",listOf("Bilim Kurgu","Dram"),setOf("atmospheric","mind_bending"),"7.6",0xFF6D28D9,0xFF1E1B4B,79),
  m("tmdb_95396","Severance",ExploreFormatFilter.SERIES,"2022","Gerilim",listOf("Gerilim","Gizem","Bilim Kurgu"),setOf("mind_bending","high_tension"),"8.4",0xFF0F766E,0xFF090D16,73),
  m("tmdb_264660","Ex Machina",ExploreFormatFilter.MOVIE,"2014","Bilim Kurgu",listOf("Bilim Kurgu","Gerilim","Dram"),setOf("mind_bending","atmospheric"),"7.7",0xFF2563EB,0xFF0F172A,81),
  m("tmdb_125988","Silo",ExploreFormatFilter.SERIES,"2023","Bilim Kurgu",listOf("Bilim Kurgu","Gizem","Dram"),setOf("atmospheric","high_tension"),"8.1",0xFF5B21B6,0xFF18181B,77),
  m("tmdb_146233","Prisoners",ExploreFormatFilter.MOVIE,"2013","Gerilim",listOf("Gerilim","Dram","Gizem"),setOf("atmospheric","high_tension"),"8.1",0xFF334155,0xFF090D16,72),
  m("tmdb_54344","The Leftovers",ExploreFormatFilter.SERIES,"2014","Dram",listOf("Dram","Gizem"),setOf("atmospheric","mind_bending"),"8.1",0xFF7E22CE,0xFF1E1B4B,69),
  m("tmdb_76341","Mad Max: Fury Road",ExploreFormatFilter.MOVIE,"2015","Aksiyon",listOf("Aksiyon","Bilim Kurgu","Gerilim"),setOf("high_tension","fresh_detour"),"7.6",0xFFDC2626,0xFF450A0A,42,true)
 )
 override fun moods()=moodData
 override fun genres()=genreData
 override suspend fun loadPersonalItems()=personal
 override suspend fun loadShelves(topGenres:List<String>):List<ExploreCuratedShelf>{
  val top=topGenres.take(3).ifEmpty{listOf("Bilim Kurgu","Dram","Gizem")}
  val a=m("tmdb_157336","Interstellar",ExploreFormatFilter.MOVIE,"2014",top[0],listOf(top[0],"Dram"),setOf("atmospheric","mind_bending"),"8.4",0xFF64748B,0xFF0F172A,88)
  val b=m("tmdb_438631","Dune: Part One",ExploreFormatFilter.MOVIE,"2021",top[0],listOf(top[0],"Dram","Aksiyon"),setOf("atmospheric"),"7.8",0xFFD97706,0xFF451A03,94,true)
  val c=m("tmdb_93740","Foundation",ExploreFormatFilter.SERIES,"2021",top[0],listOf(top[0],"Dram"),setOf("atmospheric","mind_bending"),"7.9",0xFF4338CA,0xFF090D16,76)
  val c2=m("tmdb_220289","Coherence",ExploreFormatFilter.MOVIE,"2013",top[0],listOf(top[0],"Gizem","Gerilim"),setOf("mind_bending"),"7.2",0xFF6D28D9,0xFF1E1B4B,71)
  val d=m("tmdb_46738","Incendies",ExploreFormatFilter.MOVIE,"2010",top.getOrElse(1){"Dram"},listOf(top.getOrElse(1){"Dram"},"Gizem"),setOf("atmospheric","mind_bending"),"8.2",0xFF9A3412,0xFF1C1917,85)
  val e=m("tmdb_76331","Succession",ExploreFormatFilter.SERIES,"2018",top.getOrElse(1){"Dram"},listOf(top.getOrElse(1){"Dram"}),setOf("high_tension","atmospheric"),"8.6",0xFF3F3F46,0xFF09090B,74)
  val e2=m("tmdb_496243","Parasite",ExploreFormatFilter.MOVIE,"2019",top.getOrElse(1){"Dram"},listOf(top.getOrElse(1){"Dram"},"Gerilim"),setOf("high_tension","mind_bending"),"8.5",0xFF047857,0xFF064E3B,78)
  val e3=m("tmdb_87108","Chernobyl",ExploreFormatFilter.SERIES,"2019",top.getOrElse(1){"Dram"},listOf(top.getOrElse(1){"Dram"},"Gerilim"),setOf("atmospheric","high_tension"),"8.7",0xFF475569,0xFF0F172A,82)
  val f=m("tmdb_67744","Mindhunter",ExploreFormatFilter.SERIES,"2017",top.getOrElse(2){"Gizem"},listOf(top.getOrElse(2){"Gizem"},"Gerilim","Dram"),setOf("atmospheric","mind_bending"),"8.1",0xFF7F1D1D,0xFF090D16,83)
  val g=m("tmdb_11324","Shutter Island",ExploreFormatFilter.MOVIE,"2010",top.getOrElse(2){"Gizem"},listOf(top.getOrElse(2){"Gizem"},"Gerilim","Dram"),setOf("mind_bending","atmospheric"),"8.2",0xFF1E3A8A,0xFF090D16,79)
  val f2=m("tmdb_46648","True Detective",ExploreFormatFilter.SERIES,"2014",top.getOrElse(2){"Gizem"},listOf(top.getOrElse(2){"Gizem"},"Dram","Gerilim"),setOf("atmospheric"),"8.3",0xFF78350F,0xFF1C1917,86)
  val g2=m("tmdb_77","Memento",ExploreFormatFilter.MOVIE,"2000",top.getOrElse(2){"Gizem"},listOf(top.getOrElse(2){"Gizem"},"Gerilim"),setOf("mind_bending"),"8.2",0xFF52525B,0xFF18181B,75)
  val trending=listOf(
   m("tmdb_872585","Oppenheimer",ExploreFormatFilter.MOVIE,"2023","Dram",listOf("Dram","Gerilim"),setOf("atmospheric","high_tension"),"8.1",0xFFB45309,0xFF1C1917,80),
   m("tmdb_83867","Andor",ExploreFormatFilter.SERIES,"2022","Bilim Kurgu",listOf("Bilim Kurgu","Aksiyon","Dram"),setOf("atmospheric","high_tension"),"8.2",0xFF334155,0xFF090D16,84,true),
   m("tmdb_1124","The Prestige",ExploreFormatFilter.MOVIE,"2006","Gizem",listOf("Gizem","Dram","Bilim Kurgu"),setOf("mind_bending"),"8.2",0xFF581C87,0xFF090D16,82),
   m("tmdb_62560","Mr. Robot",ExploreFormatFilter.SERIES,"2015","Gerilim",listOf("Gerilim","Dram"),setOf("mind_bending","high_tension"),"8.4",0xFF0F766E,0xFF090D16,74))
  val curated=listOf(
   m("tmdb_273481","Sicario",ExploreFormatFilter.MOVIE,"2015","Gerilim",listOf("Gerilim","Aksiyon","Dram"),setOf("atmospheric","high_tension"),"7.4",0xFF9A3412,0xFF1C1917,81,true),
   m("tmdb_215720","Constellation",ExploreFormatFilter.SERIES,"2024","Bilim Kurgu",listOf("Bilim Kurgu","Gizem","Gerilim"),setOf("mind_bending","atmospheric"),"6.9",0xFF1D4ED8,0xFF090D16,65),
   m("tmdb_300668","Annihilation",ExploreFormatFilter.MOVIE,"2018","Bilim Kurgu",listOf("Bilim Kurgu","Gizem"),setOf("atmospheric","mind_bending"),"6.8",0xFF7E22CE,0xFF064E3B,73),
   m("tmdb_65334","The Night Of",ExploreFormatFilter.SERIES,"2016","Gizem",listOf("Gizem","Dram"),setOf("atmospheric"),"8.1",0xFF334155,0xFF090D16,70))
  return listOf(
   ExploreCuratedShelf("top_genre_1","Top 1 Türün: ${top[0]} Seçkisi",ExploreListSource.TOP_GENRE_SLOT,1,listOf(a,b,c,c2)),
   ExploreCuratedShelf("top_genre_2","Top 2 Türün: ${top.getOrElse(1){"Dram"}} Seçkisi",ExploreListSource.TOP_GENRE_SLOT,2,listOf(d,e,e2,e3)),
   ExploreCuratedShelf("top_genre_3","Top 3 Türün: ${top.getOrElse(2){"Gizem"}} Seçkisi",ExploreListSource.TOP_GENRE_SLOT,3,listOf(f,g,f2,g2)),
   ExploreCuratedShelf("tmdb_trending","TMDB Trend & Popüler",ExploreListSource.TMDB,items=trending),
   ExploreCuratedShelf("curated_atmosphere","Cinethos: Atmosfer & Sinematografi",ExploreListSource.CURATED,items=curated))
 }
}
