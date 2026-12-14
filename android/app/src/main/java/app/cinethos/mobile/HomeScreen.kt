package app.cinethos.mobile

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class HomeWatchStatus { NONE, WATCHLIST, WATCHING, WATCHED }
private data class HomeMovie(val title:String,val meta:String,val rating:String,val top:Color,val bottom:Color,var status:HomeWatchStatus=HomeWatchStatus.NONE)
private data class HomeContinue(val title:String,val badge:String,val progress:String,val top:Color,val bottom:Color,val fresh:Boolean=false)
private data class HomePoster(val title:String,val top:Color,val bottom:Color)
private data class HomeUniverse(val title:String,val subtitle:String,val top:Color,val bottom:Color)
private data class HomeRecent(val title:String,val meta:String,val rating:String,val top:Color,val bottom:Color)
private data class HomeLuckyDrawItem(val title:String,val format:String,val genre:String,val year:String,val rating:String,val top:Color,val bottom:Color)

private val homeGenres = listOf("Tümü","Aksiyon","Bilim Kurgu","Dram","Gerilim","Komedi","Korku","Belgesel")
private val homeRecommendations = listOf(
    HomeMovie("Oppenheimer","2023 • Biyografi","8.6",Color(0xFFF59E0B),Color(0xFF451A03)),
    HomeMovie("Interstellar","2014 • Bilim Kurgu","8.7",Color(0xFFCBD5E1),Color(0xFF1E293B),HomeWatchStatus.WATCHED),
    HomeMovie("Blade Runner 2049","2017 • Bilim Kurgu","8.0",Color(0xFFEA580C),Color(0xFF0F766E)),
    HomeMovie("Arrival","2016 • Bilim Kurgu","7.9",Color(0xFF8B5CF6),Color(0xFF1E1B4B)),
    HomeMovie("Parasite","2019 • Gerilim","8.5",Color(0xFF10B981),Color(0xFF064E3B)),
    HomeMovie("Incendies","2010 • Dram","8.3",Color(0xFFEF4444),Color(0xFF450A0A)),
    HomeMovie("Prisoners","2013 • Gizem","8.1",Color(0xFF64748B),Color(0xFF0F172A)),
    HomeMovie("Whiplash","2014 • Dram","8.5",Color(0xFFFBBF24),Color(0xFF78350F)),
    HomeMovie("Mad Max: Fury Road","2015 • Aksiyon","8.1",Color(0xFFFB7185),Color(0xFF4C0519)),
    HomeMovie("The Prestige","2006 • Gizem","8.5",Color(0xFF60A5FA),Color(0xFF172554))
)
private val homeContinue = listOf(
    HomeContinue("Severance • S1:B4","MDR","4 / 9 Bölüm",Color(0xFF34D399),Color(0xFF064E3B),true),
    HomeContinue("The Batman","FİLM","İzleniyor",Color(0xFFF97316),Color(0xFF431407)),
    HomeContinue("Dark • S2:B5","WINDEN","5 / 8 Bölüm",Color(0xFF6366F1),Color(0xFF1E1B4B)),
    HomeContinue("Dune: Part One","FİLM","İzleniyor",Color(0xFFD97706),Color(0xFF451A03)),
    HomeContinue("Andor • S1:B7","FERRIX","7 / 12 Bölüm",Color(0xFF38BDF8),Color(0xFF0C4A6E),true)
)
private val homeTrending = listOf(
    HomePoster("Dune: Part Two",Color(0xFFD97706),Color(0xFF451A03)),
    HomePoster("Oppenheimer",Color(0xFFF59E0B),Color(0xFF451A03)),
    HomePoster("Poor Things",Color(0xFF8B5CF6),Color(0xFF1E1B4B)),
    HomePoster("The Batman",Color(0xFFEF4444),Color(0xFF450A0A)),
    HomePoster("Interstellar",Color(0xFFCBD5E1),Color(0xFF1E293B)),
    HomePoster("Godzilla x Kong",Color(0xFF10B981),Color(0xFF064E3B)),
    HomePoster("Blade Runner 2049",Color(0xFFEA580C),Color(0xFF0F766E)),
    HomePoster("Severance",Color(0xFF34D399),Color(0xFF064E3B)),
    HomePoster("Parasite",Color(0xFF059669),Color(0xFF022C22)),
    HomePoster("Arrival",Color(0xFF6366F1),Color(0xFF1E1B4B))
)
private val homeUniverses = listOf(
    HomeUniverse("Dune Evreni","2 Film",Color(0xFFD97706),Color(0xFF451A03)),
    HomeUniverse("Nolan Seçkisi","8 Film",Color(0xFF3B82F6),Color(0xFF172554)),
    HomeUniverse("Blade Runner","2 Film",Color(0xFFEA580C),Color(0xFF0F766E)),
    HomeUniverse("A24 Yapımları","15 Film",Color(0xFF10B981),Color(0xFF064E3B))
)
private val homeRecent = listOf(
    HomeRecent("Anatomy of a Fall","2023 • Dram","7.9",Color(0xFFEF4444),Color(0xFF450A0A)),
    HomeRecent("Killers of the Flower Moon","2023 • Dram","7.7",Color(0xFF92400E),Color(0xFF451A03)),
    HomeRecent("The Holdovers","2023 • Komedi","7.9",Color(0xFF10B981),Color(0xFF064E3B)),
    HomeRecent("American Fiction","2023 • Komedi","7.6",Color(0xFF3B82F6),Color(0xFF1E3A8A))
)


@Composable
private fun HomeSparkleIcon(modifier: Modifier = Modifier, tint: Color = CinethosColors.Accent, size: androidx.compose.ui.unit.Dp = 22.dp) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outer = this.size.width * 0.45f
        val inner = this.size.width * 0.15f
        val path = Path().apply {
            moveTo(cx, cy - outer)
            lineTo(cx + inner, cy - inner)
            lineTo(cx + outer, cy)
            lineTo(cx + inner, cy + inner)
            lineTo(cx, cy + outer)
            lineTo(cx - inner, cy + inner)
            lineTo(cx - outer, cy)
            lineTo(cx - inner, cy - inner)
            close()
        }
        drawPath(path, tint)
    }
}

@Composable
private fun HomeSectionTitle(title:String, action:String?=null, onAction:()->Unit={}) {
    Row(Modifier.fillMaxWidth().padding(start=16.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
        Text(title,color=CinethosColors.TextPrimary,fontSize=18.sp,fontWeight=FontWeight.Bold)
        if(action!=null) Text(action,color=CinethosColors.TextTertiary,fontSize=12.sp,modifier=Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick=onAction).padding(horizontal=12.dp,vertical=10.dp))
    }
}


@Composable
private fun HomeHero(onDetails:()->Unit,onSave:()->Unit) {
    Box(
        Modifier.fillMaxWidth().height(296.dp).clickable(onClick=onDetails)
            .background(Brush.verticalGradient(listOf(Color(0xFF9C7344),Color(0xFF5A422B),CinethosColors.Background)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w=size.width
            val h=size.height
            drawCircle(
                brush=Brush.radialGradient(
                    colors=listOf(Color(0xFFE7C288).copy(alpha=.48f),Color.Transparent),
                    center=Offset(w*.56f,h*.22f),radius=w*.55f
                ),
                radius=w*.55f,center=Offset(w*.56f,h*.22f)
            )
            val dune=Path().apply {
                moveTo(0f,h*.48f)
                quadraticTo(w*.35f,h*.34f,w*.72f,h*.44f)
                quadraticTo(w*.90f,h*.49f,w,h*.39f)
                lineTo(w,h);lineTo(0f,h);close()
            }
            drawPath(dune,Brush.verticalGradient(listOf(Color(0xFFC29056).copy(alpha=.68f),CinethosColors.Background)))
            drawRect(
                brush=Brush.verticalGradient(
                    colors=listOf(Color.Transparent,CinethosColors.Background.copy(alpha=.94f)),
                    startY=h*.36f,endY=h
                )
            )
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal=16.dp,vertical=14.dp)) {
            Text("ÖNE ÇIKAN YAPIM",color=CinethosColors.Accent,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=1.1.sp)
            Spacer(Modifier.height(4.dp))
            Text("Dune: Part Two",color=CinethosColors.TextPrimary,fontSize=28.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.5).sp)
            Spacer(Modifier.height(4.dp))
            Text("2024 • Bilim Kurgu • 8.9 ★",color=CinethosColors.TextTertiary,fontSize=13.sp)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                Row(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(CinethosColors.Accent)
                        .clickable(onClick=onDetails).padding(horizontal=18.dp,vertical=10.dp),
                    verticalAlignment=Alignment.CenterVertically
                ) {
                    Text("Detayları Gör",color=CinethosColors.Background,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward,null,tint=CinethosColors.Background,modifier=Modifier.size(16.dp))
                }
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(CinethosColors.CardSurface)
                        .border(1.dp,CinethosColors.CardBorder,RoundedCornerShape(10.dp)).clickable(onClick=onSave),
                    contentAlignment=Alignment.Center
                ) { Icon(Icons.Outlined.BookmarkBorder,"Listeye ekle",tint=CinethosColors.TextPrimary) }
            }
        }
    }
}

@Composable
private fun HomeContinueCard(item:HomeContinue,onClick:()->Unit) {
    Column(Modifier.width(164.dp).clip(RoundedCornerShape(12.dp)).background(CinethosColors.CardSurface).border(1.dp,CinethosColors.CardBorder,RoundedCornerShape(12.dp)).clickable(onClick=onClick).padding(8.dp)) {
        Box(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(6.dp)).background(Brush.verticalGradient(listOf(item.top,item.bottom)))) {
            if(item.fresh) Text("YENİ",Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(5.dp)).background(CinethosColors.Accent).padding(horizontal=5.dp,vertical=2.dp),color=CinethosColors.Background,fontSize=8.sp,fontWeight=FontWeight.ExtraBold)
            Row(Modifier.align(Alignment.BottomStart).padding(8.dp),verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Rounded.PlayArrow,null,tint=Color.White,modifier=Modifier.size(14.dp)); Spacer(Modifier.width(4.dp))
                Text(item.badge,color=Color.White,fontSize=9.sp,fontWeight=FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp)); Text(item.title,color=CinethosColors.TextPrimary,fontSize=12.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp)); Text(item.progress,color=if(item.fresh) CinethosColors.Accent else CinethosColors.TextTertiary,fontSize=10.sp,maxLines=1)
    }
}

@Composable
private fun HomeMovieCard(movie:HomeMovie,onStatus:(HomeWatchStatus)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    val icon=when(movie.status){HomeWatchStatus.NONE->Icons.Rounded.Add;HomeWatchStatus.WATCHLIST->Icons.Rounded.Bookmark;HomeWatchStatus.WATCHING->Icons.Rounded.PlayArrow;HomeWatchStatus.WATCHED->Icons.Rounded.Check}
    Column(Modifier.width(126.dp).clip(RoundedCornerShape(14.dp)).background(CinethosColors.CardSurface).border(1.dp,CinethosColors.CardBorder,RoundedCornerShape(14.dp)).padding(6.dp)) {
        Box(Modifier.fillMaxWidth().height(166.dp).clip(RoundedCornerShape(10.dp)).background(Brush.verticalGradient(listOf(movie.top,movie.bottom)))) {
            Text("${movie.rating} ★",Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(.55f)).padding(horizontal=6.dp,vertical=2.dp),color=Color(0xFFFBBF24),fontSize=10.sp,fontWeight=FontWeight.SemiBold)
            Box(Modifier.align(Alignment.BottomEnd).padding(6.dp)) {
                IconButton(onClick={expanded=true},modifier=Modifier.size(30.dp).clip(CircleShape).background(Color.Black.copy(.7f))) { Icon(icon,null,tint=if(movie.status==HomeWatchStatus.NONE) Color.White else CinethosColors.Accent,modifier=Modifier.size(17.dp)) }
                DropdownMenu(expanded, onDismissRequest={expanded=false},containerColor=CinethosColors.SurfaceRaised,border=BorderStroke(1.dp,CinethosColors.CardBorder)) {
                    listOf("İzlenecekler" to HomeWatchStatus.WATCHLIST,"İzleniyor" to HomeWatchStatus.WATCHING,"İzlendi" to HomeWatchStatus.WATCHED).forEach { (label,status) ->
                        DropdownMenuItem(text={Text(label,color=if(movie.status==status) CinethosColors.Accent else CinethosColors.TextPrimary)},onClick={onStatus(status);expanded=false})
                    }
                    DropdownMenuItem(text={Text("Listeden Çıkar",color=if(movie.status==HomeWatchStatus.NONE) CinethosColors.TextTertiary else Color(0xFFEF4444))},enabled=movie.status!=HomeWatchStatus.NONE,onClick={onStatus(HomeWatchStatus.NONE);expanded=false},leadingIcon={Icon(Icons.Rounded.Close,null,tint=Color(0xFFEF4444))})
                }
            }
        }
        Spacer(Modifier.height(8.dp)); Text(movie.title,Modifier.padding(horizontal=4.dp),color=CinethosColors.TextPrimary,fontSize=13.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
        Spacer(Modifier.height(3.dp)); Text(movie.meta,Modifier.padding(horizontal=4.dp),color=CinethosColors.TextTertiary,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

@Composable
private fun HomeRankCard(movie:HomePoster,rank:Int) {
    Box(Modifier.width(146.dp).height(166.dp)) {
        Text("$rank",Modifier.align(Alignment.BottomStart),fontSize=116.sp,fontWeight=FontWeight.Black,color=CinethosColors.Accent.copy(.15f),letterSpacing=(-4).sp)
        Box(Modifier.align(Alignment.BottomEnd).width(100.dp).height(150.dp).clip(RoundedCornerShape(10.dp)).background(Brush.verticalGradient(listOf(movie.top,movie.bottom))).border(1.dp,CinethosColors.CardBorder,RoundedCornerShape(10.dp)).padding(8.dp)) {
            Text(movie.title,Modifier.align(Alignment.BottomStart),color=Color.White,fontSize=11.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HomeGenreChip(genre:String,selected:Boolean,onClick:()->Unit) {
    val bg by animateColorAsState(if(selected) CinethosColors.Accent else CinethosColors.SurfaceRaised,label="genreBg")
    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(bg).border(1.dp,if(selected) CinethosColors.Accent else CinethosColors.CardBorder,RoundedCornerShape(20.dp)).clickable(onClick=onClick).padding(horizontal=15.dp,vertical=8.dp)) {
        Text(genre,color=if(selected) CinethosColors.Background else CinethosColors.TextPrimary,fontSize=12.sp,fontWeight=if(selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
private fun HomeUniverseCard(item:HomeUniverse) {
    Box(Modifier.width(228.dp).height(92.dp).clip(RoundedCornerShape(12.dp)).background(Brush.horizontalGradient(listOf(item.top,item.bottom))).border(1.dp,CinethosColors.CardBorder,RoundedCornerShape(12.dp)).padding(12.dp)) {
        Column(Modifier.align(Alignment.BottomStart)) { Text(item.title,color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Bold); Text(item.subtitle,color=Color.White.copy(.78f),fontSize=11.sp) }
    }
}

@Composable
private fun HomeRecentCard(item:HomeRecent) {
    Row(Modifier.width(236.dp).height(84.dp).clip(RoundedCornerShape(12.dp)).background(CinethosColors.CardSurface).border(1.dp,CinethosColors.CardBorder,RoundedCornerShape(12.dp)).padding(8.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(48.dp,68.dp).clip(RoundedCornerShape(8.dp)).background(Brush.verticalGradient(listOf(item.top,item.bottom))))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) { Text(item.title,color=CinethosColors.TextPrimary,fontSize=12.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis); Spacer(Modifier.height(3.dp)); Text(item.meta,color=CinethosColors.TextTertiary,fontSize=10.sp); Spacer(Modifier.height(4.dp)); Text("${item.rating} ★",color=Color(0xFFFBBF24),fontSize=10.sp,fontWeight=FontWeight.SemiBold) }
    }
}


@Composable
private fun ReelDrumSlot(
    topValue:String,
    centerValue:String,
    bottomValue:String,
    spinning:Boolean,
    settled:Boolean
) {
    val borderColor by animateColorAsState(
        targetValue=when { spinning -> CinethosColors.Accent.copy(alpha=.7f); settled -> CinethosColors.Accent; else -> CinethosColors.CardBorder },
        animationSpec=tween(220),label="reelBorder"
    )
    Box(
        Modifier.fillMaxWidth().height(114.dp).clip(RoundedCornerShape(14.dp))
            .background(CinethosColors.Background).border(1.dp,borderColor,RoundedCornerShape(14.dp))
            .padding(horizontal=16.dp),
        contentAlignment=Alignment.Center
    ) {
        Box(
            Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(8.dp))
                .background(CinethosColors.Accent.copy(alpha=if(settled).14f else .06f))
                .border(1.dp,CinethosColors.Accent.copy(alpha=if(settled).45f else .18f),RoundedCornerShape(8.dp))
        )
        Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.SpaceEvenly,horizontalAlignment=Alignment.CenterHorizontally) {
            Text(topValue,color=CinethosColors.TextTertiary.copy(alpha=if(spinning).55f else .38f),fontSize=12.sp,fontWeight=FontWeight.Medium,maxLines=1,softWrap=false,overflow=TextOverflow.Ellipsis)
            Text(centerValue,color=if(settled) CinethosColors.Accent else CinethosColors.TextPrimary,fontSize=if(centerValue.length>18)17.sp else 20.sp,fontWeight=FontWeight.ExtraBold,maxLines=1,softWrap=false,overflow=TextOverflow.Ellipsis)
            Text(bottomValue,color=CinethosColors.TextTertiary.copy(alpha=if(spinning).55f else .38f),fontSize=12.sp,fontWeight=FontWeight.Medium,maxLines=1,softWrap=false,overflow=TextOverflow.Ellipsis)
        }
    }
}


@Composable
private fun HomeLuckyDraw(onResultClick:(String)->Unit = {}) {
    val formats=listOf("Film","Dizi")
    val catalog=listOf(
        HomeLuckyDrawItem("Dune: Part Two","Film","Bilim Kurgu","2024","8.9",Color(0xFFD97706),Color(0xFF451A03)),
        HomeLuckyDrawItem("Blade Runner 2049","Film","Bilim Kurgu","2017","8.0",Color(0xFFEA580C),Color(0xFF0F766E)),
        HomeLuckyDrawItem("Interstellar","Film","Bilim Kurgu","2014","8.7",Color(0xFFCBD5E1),Color(0xFF1E293B)),
        HomeLuckyDrawItem("Mad Max: Fury Road","Film","Aksiyon","2015","8.1",Color(0xFFFB7185),Color(0xFF4C0519)),
        HomeLuckyDrawItem("The Batman","Film","Aksiyon","2022","7.8",Color(0xFFEF4444),Color(0xFF450A0A)),
        HomeLuckyDrawItem("Whiplash","Film","Dram","2014","8.5",Color(0xFFFBBF24),Color(0xFF78350F)),
        HomeLuckyDrawItem("Anatomy of a Fall","Film","Dram","2023","7.9",Color(0xFFEF4444),Color(0xFF450A0A)),
        HomeLuckyDrawItem("Parasite","Film","Gerilim","2019","8.5",Color(0xFF10B981),Color(0xFF064E3B)),
        HomeLuckyDrawItem("Prisoners","Film","Gizem","2013","8.1",Color(0xFF64748B),Color(0xFF0F172A)),
        HomeLuckyDrawItem("The Holdovers","Film","Komedi","2023","7.9",Color(0xFF34D399),Color(0xFF064E3B)),
        HomeLuckyDrawItem("Severance","Dizi","Bilim Kurgu","2022","8.7",Color(0xFF34D399),Color(0xFF064E3B)),
        HomeLuckyDrawItem("Silo","Dizi","Bilim Kurgu","2023","8.1",Color(0xFF38BDF8),Color(0xFF0C4A6E)),
        HomeLuckyDrawItem("Andor","Dizi","Aksiyon","2022","8.4",Color(0xFF60A5FA),Color(0xFF172554)),
        HomeLuckyDrawItem("Dark","Dizi","Gizem","2017","8.7",Color(0xFF6366F1),Color(0xFF1E1B4B)),
        HomeLuckyDrawItem("Chernobyl","Dizi","Dram","2019","9.3",Color(0xFF94A3B8),Color(0xFF1E293B)),
        HomeLuckyDrawItem("The Bear","Dizi","Komedi","2022","8.6",Color(0xFFF59E0B),Color(0xFF451A03)),
        HomeLuckyDrawItem("True Detective","Dizi","Gerilim","2014","8.9",Color(0xFF475569),Color(0xFF0F172A))
    )
    var phase by remember { mutableIntStateOf(0) }
    var format by remember { mutableStateOf<String?>(null) }
    var genre by remember { mutableStateOf<String?>(null) }
    var pickedItem by remember { mutableStateOf<HomeLuckyDrawItem?>(null) }
    var spinning by remember { mutableStateOf(false) }
    var spinRequest by remember { mutableIntStateOf(0) }
    var reelPool by remember { mutableStateOf(formats) }
    var reelIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(spinRequest) {
        if(spinRequest==0) return@LaunchedEffect
        val phaseAtStart=phase
        val pool=when(phaseAtStart) {
            0 -> formats
            1 -> catalog.filter { it.format==format }.map { it.genre }.distinct().ifEmpty { listOf("Bilim Kurgu") }
            else -> catalog.filter { it.format==format && it.genre==genre }.map { it.title }
                .ifEmpty { catalog.filter { it.format==format }.map { it.title } }
        }
        reelPool=pool
        val safePool=pool.ifEmpty { formats }
        val target=safePool.indices.random()
        spinning=true
        repeat(if(phaseAtStart==0)8 else if(phaseAtStart==1)10 else 12) { index ->
            reelIndex=index%safePool.size
            delay(if(phaseAtStart==0)55L else 50L)
        }
        val remaining=((target-reelIndex+safePool.size)%safePool.size)+safePool.size
        for(index in 1..remaining) {
            reelIndex=(reelIndex+1)%safePool.size
            delay(65L+index*12L)
        }
        when(phaseAtStart) {
            0 -> { format=safePool[target];genre=null;pickedItem=null;phase=1 }
            1 -> { genre=safePool[target];pickedItem=null;phase=2 }
            else -> {
                val matching=catalog.filter { it.format==format && it.genre==genre }
                    .ifEmpty { catalog.filter { it.format==format } }
                pickedItem=matching.firstOrNull { it.title==safePool[target] }
                phase=3
            }
        }
        spinning=false
    }

    val safePool=reelPool.ifEmpty { formats }
    val safeIndex=reelIndex.mod(safePool.size)
    val centerValue=when {
        spinning -> safePool[safeIndex]
        phase==1 -> format.orEmpty()
        phase==2 -> genre.orEmpty()
        phase==3 -> pickedItem?.title.orEmpty()
        else -> ""
    }
    val topValue=if(phase==0 && !spinning) "" else safePool[(safeIndex-1+safePool.size)%safePool.size]
    val bottomValue=if(phase==0 && !spinning) "" else safePool[(safeIndex+1)%safePool.size]
    val summary=listOfNotNull(format,genre).joinToString(" • ")
    val buttonText=when {
        spinning -> "Çevriliyor..."
        phase==0 -> "Çarkı Çevir"
        phase==1 -> "Türü Seç"
        phase==2 -> "İçeriği Seç"
        else -> "Tekrar Çevir"
    }

    Column(
        Modifier.fillMaxWidth().padding(horizontal=16.dp).clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(CinethosColors.SurfaceRaised,CinethosColors.CardSurface)))
            .border(1.dp,CinethosColors.CardBorder,RoundedCornerShape(18.dp)).padding(16.dp),
        horizontalAlignment=Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            HomeSparkleIcon(size=22.dp)
            Text("Bugün Ne İzlesem?",color=CinethosColors.TextPrimary,fontSize=18.sp,fontWeight=FontWeight.Bold)
        }
        Spacer(Modifier.height(14.dp))
        ReelDrumSlot(topValue,centerValue,bottomValue,spinning,settled=!spinning && phase>0)
        Spacer(Modifier.height(12.dp))
        Button(
            onClick={
                if(!spinning) {
                    if(phase==3) { phase=0;format=null;genre=null;pickedItem=null;reelPool=formats;reelIndex=0 }
                    spinRequest++
                }
            },
            enabled=!spinning,
            colors=ButtonDefaults.buttonColors(containerColor=CinethosColors.Accent,contentColor=CinethosColors.Background,disabledContainerColor=CinethosColors.SurfaceRaised,disabledContentColor=CinethosColors.TextTertiary),
            shape=RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth().height(48.dp)
        ) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                HomeSparkleIcon(tint=if(spinning) CinethosColors.TextTertiary else CinethosColors.Background,size=18.dp)
                Text(buttonText,fontSize=14.sp,fontWeight=FontWeight.Bold,maxLines=1,softWrap=false)
            }
        }
        Box(Modifier.fillMaxWidth().padding(top=10.dp).height(24.dp),contentAlignment=Alignment.Center) {
            Text(summary,color=CinethosColors.Accent,fontSize=12.sp,fontWeight=FontWeight.SemiBold,textAlign=androidx.compose.ui.text.style.TextAlign.Center,maxLines=1,softWrap=false,overflow=TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth().height(184.dp).clip(RoundedCornerShape(14.dp))
                .background(
                    if(pickedItem!=null) Brush.verticalGradient(listOf(pickedItem!!.top,pickedItem!!.bottom))
                    else Brush.verticalGradient(listOf(CinethosColors.SurfaceRaised,CinethosColors.Background))
                )
                .border(1.dp,if(pickedItem!=null) CinethosColors.Accent.copy(alpha=.45f) else CinethosColors.CardBorder,RoundedCornerShape(14.dp))
                .clickable(enabled=pickedItem!=null) { pickedItem?.let { onResultClick(it.title) } },
            contentAlignment=Alignment.Center
        ) {
            if(pickedItem!=null) {
                val item=pickedItem!!
                Box(Modifier.align(Alignment.TopEnd).padding(8.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha=.55f)).padding(horizontal=7.dp,vertical=3.dp)) {
                    Text("${item.rating} ★",color=Color(0xFFFBBF24),fontSize=11.sp,fontWeight=FontWeight.Bold)
                }
                Column(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(alpha=.88f))).let { it })
                        .padding(12.dp)
                ) {
                    Text(item.title,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.ExtraBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text("${item.format} • ${item.genre} • ${item.year}",color=Color.White.copy(alpha=.82f),fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            } else {
                HomeSparkleIcon(tint=CinethosColors.Accent.copy(alpha=.25f),size=34.dp)
            }
        }
    }
}

@Composable
fun CinethosHomeScreen(
    onSearchClick:()->Unit={},
    onSeeAllRecommendedClick:()->Unit={},
    onSeeAllContinueWatchingClick:()->Unit={},
    onSeeAllUniversesClick:()->Unit={},
    onSeeAllRecentlyAddedClick:()->Unit={},
    modifier:Modifier=Modifier,
    onLuckyResultClick:(String)->Unit = {}
) {
    var movies by remember { mutableStateOf(homeRecommendations) }
    var genre by remember { mutableStateOf("Tümü") }
    val filtered=remember(movies,genre) { if(genre=="Tümü") movies else movies.filter{it.meta.contains(genre,true)}.ifEmpty{movies} }
    Column(modifier.fillMaxSize().background(CinethosColors.Background)) {
        LazyColumn(contentPadding=PaddingValues(bottom=28.dp)) {
            item { HomeHero(onDetails={},onSave={}) }
            item {
                Spacer(Modifier.height(20.dp)); HomeSectionTitle("İzlemeye Devam Et", "Tümünü Gör", onSeeAllContinueWatchingClick); Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth()) {
                    LazyRow(contentPadding=PaddingValues(start=16.dp,end=54.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) { items(homeContinue){HomeContinueCard(it,{})} }
                    Box(
                        Modifier.align(Alignment.CenterEnd).padding(end=8.dp)
                            .size(34.dp).clip(CircleShape)
                            .background(CinethosColors.SurfaceRaised.copy(alpha=0.94f))
                            .border(1.dp,CinethosColors.CardBorder,CircleShape)
                            .clickable(onClick=onSeeAllContinueWatchingClick),
                        contentAlignment=Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ChevronRight,contentDescription="Devamını gör",tint=CinethosColors.TextPrimary)
                    }
                }
            }
            item {
                Spacer(Modifier.height(22.dp)); HomeSectionTitle("Türlere Göre Keşfet"); Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) { items(homeGenres){HomeGenreChip(it,genre==it){genre=it}} }
            }
            item {
                Spacer(Modifier.height(22.dp)); HomeSectionTitle(if(genre=="Tümü") "Sana Özel" else "Sana Özel • $genre","Tümünü Gör",onSeeAllRecommendedClick); Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) { items(filtered){ movie -> HomeMovieCard(movie){status->movies=movies.map{if(it.title==movie.title) it.copy(status=status) else it}} } }
            }
            item {
                Spacer(Modifier.height(24.dp)); HomeSectionTitle("Top 10 Trendler"); Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)) { items(homeTrending){index->HomeRankCard(index,homeTrending.indexOf(index)+1)} }
            }
            item {
                Spacer(Modifier.height(24.dp)); HomeSectionTitle("Sinema Evrenleri","Tümünü Gör",onSeeAllUniversesClick); Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) { items(homeUniverses){HomeUniverseCard(it)} }
            }
            item {
                Spacer(Modifier.height(24.dp)); HomeSectionTitle("Yeni Eklenenler","Tümünü Gör",onSeeAllRecentlyAddedClick); Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) { items(homeRecent){HomeRecentCard(it)} }
            }
            item { Spacer(Modifier.height(32.dp)); HomeLuckyDraw(onLuckyResultClick); Spacer(Modifier.height(16.dp)) }
        }
    }
}
