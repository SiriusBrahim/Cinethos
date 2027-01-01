package app.cinethos.mobile

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.cinethos.mobile.about.rememberReducedMotion
import app.cinethos.mobile.core.designsystem.CinethosLayout
import app.cinethos.mobile.core.designsystem.CinethosResponsiveRoot
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.layout.ContentScale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class HomeMovie(val title:String,val meta:String,val rating:String,val top:Color,val bottom:Color,val status:DetailWatchState=DetailWatchState.NONE,val matchPercent:Int?=null,val isSampleMatchPercent:Boolean=true,val posterUrl:String?=null,val genreTags:Set<String> = emptySet())
private data class HomeContinue(val title:String,val badge:String,val progress:String,val top:Color,val bottom:Color,val fresh:Boolean=false)
private data class HomePoster(val title:String,val top:Color,val bottom:Color,val matchPercent:Int?=null,val isSampleMatchPercent:Boolean=true,val posterUrl:String?=null)
private data class HomeUniverse(val title:String,val subtitle:String,val top:Color,val bottom:Color)
private data class HomeRecent(val title:String,val meta:String,val rating:String,val top:Color,val bottom:Color,val matchPercent:Int?=null,val isSampleMatchPercent:Boolean=true,val posterUrl:String?=null)
private data class HomeFeatured(val title:String,val meta:String,val rating:String,val top:Color,val bottom:Color,val backdropUrl:String?=null)
private val homeGenres by lazy { listOf("Tümü") + homeRecommendations.flatMap { it.genreTags }.distinct().sorted() }
private val homeFeatured = listOf(
    HomeFeatured("Dune: Part Two","2024 • Bilim Kurgu","8.9",Color(0xFFD97706),Color(0xFF451A03)),
    HomeFeatured("Oppenheimer","2023 • Biyografi / Dram","8.6",Color(0xFFF59E0B),Color(0xFF451A03)),
    HomeFeatured("Interstellar","2014 • Bilim Kurgu","8.7",Color(0xFFCBD5E1),Color(0xFF1E293B)),
    HomeFeatured("Parasite","2019 • Gerilim","8.5",Color(0xFF10B981),Color(0xFF064E3B))
)
private val homeRecommendations = listOf(
    HomeMovie("Oppenheimer","2023 • Biyografi","8.6",Color(0xFFF59E0B),Color(0xFF451A03),matchPercent=92,genreTags=setOf("Biyografi","Dram")),
    HomeMovie("Interstellar","2014 • Bilim Kurgu","8.7",Color(0xFFCBD5E1),Color(0xFF1E293B),DetailWatchState.WATCHED,matchPercent=96,genreTags=setOf("Bilim Kurgu","Dram","Macera")),
    HomeMovie("Blade Runner 2049","2017 • Bilim Kurgu","8.0",Color(0xFFEA580C),Color(0xFF0F766E),matchPercent=88,genreTags=setOf("Bilim Kurgu","Dram")),
    HomeMovie("Arrival","2016 • Bilim Kurgu","7.9",Color(0xFF8B5CF6),Color(0xFF1E1B4B),matchPercent=84,genreTags=setOf("Bilim Kurgu","Dram","Gizem")),
    HomeMovie("Parasite","2019 • Gerilim","8.5",Color(0xFF10B981),Color(0xFF064E3B),matchPercent=79,genreTags=setOf("Gerilim","Dram","Komedi")),
    HomeMovie("Incendies","2010 • Dram","8.3",Color(0xFFEF4444),Color(0xFF450A0A),matchPercent=76,genreTags=setOf("Dram","Gizem","Savaş")),
    HomeMovie("Prisoners","2013 • Gizem","8.1",Color(0xFF64748B),Color(0xFF0F172A),matchPercent=73,genreTags=setOf("Gerilim","Suç","Gizem","Dram")),
    HomeMovie("Whiplash","2014 • Dram","8.5",Color(0xFFFBBF24),Color(0xFF78350F),matchPercent=71,genreTags=setOf("Dram","Müzik")),
    HomeMovie("Mad Max: Fury Road","2015 • Aksiyon","8.1",Color(0xFFFB7185),Color(0xFF4C0519),matchPercent=68,genreTags=setOf("Aksiyon","Macera","Bilim Kurgu")),
    HomeMovie("The Prestige","2006 • Gizem","8.5",Color(0xFF60A5FA),Color(0xFF172554),matchPercent=65,genreTags=setOf("Gizem","Dram","Gerilim"))
)
private val homeContinue = listOf(
    HomeContinue("Severance • S1:B4","MDR","4 / 9 Bölüm",Color(0xFF34D399),Color(0xFF064E3B),true),
    HomeContinue("The Batman","FİLM","İzleniyor",Color(0xFFF97316),Color(0xFF431407)),
    HomeContinue("Dark • S2:B5","WINDEN","5 / 8 Bölüm",Color(0xFF6366F1),Color(0xFF1E1B4B)),
    HomeContinue("Dune: Part One","FİLM","İzleniyor",Color(0xFFD97706),Color(0xFF451A03)),
    HomeContinue("Andor • S1:B7","FERRIX","7 / 12 Bölüm",Color(0xFF38BDF8),Color(0xFF0C4A6E),true)
)
private val homeTrending = listOf(
    HomePoster("Dune: Part Two",Color(0xFFD97706),Color(0xFF451A03),96),
    HomePoster("Oppenheimer",Color(0xFFF59E0B),Color(0xFF451A03),91),
    HomePoster("Poor Things",Color(0xFF8B5CF6),Color(0xFF1E1B4B),78),
    HomePoster("The Batman",Color(0xFFEF4444),Color(0xFF450A0A),74),
    HomePoster("Interstellar",Color(0xFFCBD5E1),Color(0xFF1E293B),88),
    HomePoster("Godzilla x Kong",Color(0xFF10B981),Color(0xFF064E3B),63),
    HomePoster("Blade Runner 2049",Color(0xFFEA5808),Color(0xFF0F766E),86),
    HomePoster("Severance",Color(0xFF34D399),Color(0xFF064E3B),82),
    HomePoster("Parasite",Color(0xFF059669),Color(0xFF022C22),77),
    HomePoster("Arrival",Color(0xFF6366F1),Color(0xFF1E1B4B),84)
)
private val homeUniverses = listOf(
    HomeUniverse("Dune Evreni","2 Film",Color(0xFFD97706),Color(0xFF451A03)),
    HomeUniverse("Nolan Seçkisi","8 Film",Color(0xFF3B82F6),Color(0xFF172554)),
    HomeUniverse("Blade Runner","2 Film",Color(0xFFEA580C),Color(0xFF0F766E)),
    HomeUniverse("A24 Yapımları","15 Film",Color(0xFF10B981),Color(0xFF064E3B))
)
private val homeRecent = listOf(
    HomeRecent("Anatomy of a Fall","2023 • Dram","7.9",Color(0xFFEF4444),Color(0xFF450A0A),88),
    HomeRecent("Killers of the Flower Moon","2023 • Dram","7.7",Color(0xFF92400E),Color(0xFF451A03),84),
    HomeRecent("The Holdovers","2023 • Komedi","7.9",Color(0xFF10B981),Color(0xFF064E3B),82),
    HomeRecent("American Fiction","2023 • Komedi","7.6",Color(0xFF3B82F6),Color(0xFF1E3A8A),79)
)


@Composable
private fun HomeSparkleIcon(modifier: Modifier = Modifier, tint: Color? = null, size: androidx.compose.ui.unit.Dp = 22.dp) {
    val iconTint = tint ?: LocalCinethosPalette.current.accent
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
        drawPath(path, iconTint)
    }
}

@Composable
private fun HomeSectionTitle(title:String, action:String?=null, onAction:()->Unit={}) {
    Row(
        Modifier.fillMaxWidth().padding(start = CinethosSpacing.ScreenHorizontal, end = CinethosSpacing.Xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            title,
            color = LocalCinethosPalette.current.textPrimary,
            style = CinethosTypography.SectionTitle,
            modifier = Modifier.weight(1f)
        )
        if (action != null) Text(
            action,
            color = LocalCinethosPalette.current.textSecondary,
            style = CinethosTypography.LabelMedium,
            modifier = Modifier
                .sizeIn(minWidth = CinethosSpacing.TouchTarget, minHeight = CinethosSpacing.TouchTarget)
                .testTag("home-section-action")
                .clip(CinethosShapes.Small)
                .clickable(role = Role.Button, onClick = onAction)
                .padding(horizontal = CinethosSpacing.Md, vertical = 10.dp)
        )
    }
}


@Composable
private fun HomeHero(item:HomeFeatured,isSaved:Boolean,onDetails:()->Unit,onSave:()->Unit) {
    val palette = LocalCinethosPalette.current
    val addWatchlistLabel = stringResource(R.string.a11y_watchlist_add_short)
    val removeWatchlistLabel = stringResource(R.string.a11y_watchlist_remove_short)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 296.dp)
            .clickable(role = Role.Button, onClick = onDetails)
            .background(Brush.verticalGradient(listOf(item.top,item.bottom,palette.background)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w=size.width
            val h=size.height
            drawCircle(
                brush=Brush.radialGradient(
                    colors=listOf(item.top.copy(alpha=.48f),Color.Transparent),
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
            drawPath(dune,Brush.verticalGradient(listOf(item.top.copy(alpha=.68f),palette.background)))
            drawRect(
                brush=Brush.verticalGradient(
                    colors=listOf(Color.Transparent,palette.background.copy(alpha=.94f)),
                    startY=h*.36f,endY=h
                )
            )
        }
        if (!item.backdropUrl.isNullOrBlank()) {
            CinethosAsyncImage(
                model = item.backdropUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.04f), Color.Black.copy(alpha = 0.38f), palette.background)
                    )
                )
            )
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal,vertical=14.dp)) {
            Text("ÖNE ÇIKAN YAPIM",color=LocalCinethosPalette.current.accent,style=CinethosTypography.Caption,fontWeight=FontWeight.Bold,letterSpacing=1.1.sp)
            Spacer(Modifier.height(4.dp))
            Text(item.title,color=LocalCinethosPalette.current.textPrimary,style=CinethosTypography.Display,letterSpacing=(-.5).sp)
            Spacer(Modifier.height(4.dp))
            Text("${item.meta} • ${item.rating} ★",color=LocalCinethosPalette.current.textSecondary,style=CinethosTypography.LabelMedium)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).sizeIn(minWidth=48.dp,minHeight=48.dp).testTag("home-hero-details-action-${item.title}").clip(CinethosShapes.Button).background(LocalCinethosPalette.current.accent)
                        .clickable(role = Role.Button, onClick=onDetails).padding(horizontal = CinethosSpacing.ScreenHorizontal, vertical = 10.dp),
                    verticalAlignment=Alignment.CenterVertically
                ) {
                    Text("Detayları Gör",color=palette.background,style=CinethosTypography.Button)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward,null,tint=palette.background,modifier=Modifier.size(16.dp))
                }
                Box(
                    Modifier.size(48.dp).clip(CinethosShapes.Button).background(LocalCinethosPalette.current.cardSurface)
                        .border(1.dp,LocalCinethosPalette.current.divider,CinethosShapes.Button).clickable(role = Role.Button, onClick=onSave),
                    contentAlignment=Alignment.Center
                ) { Icon(if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,if (isSaved) removeWatchlistLabel else addWatchlistLabel,tint=if (isSaved) LocalCinethosPalette.current.accent else LocalCinethosPalette.current.textPrimary) }
            }
        }
    }
}

@Composable
private fun HomeContinueCard(item:HomeContinue,onClick:()->Unit) {
    Column(Modifier.width(176.dp).clip(CinethosShapes.SmallCard).background(LocalCinethosPalette.current.cardSurface).border(1.dp,LocalCinethosPalette.current.divider,CinethosShapes.SmallCard).clickable(role = Role.Button, onClick=onClick).padding(8.dp)) {
        Box(Modifier.fillMaxWidth().height(64.dp).clip(CinethosShapes.Small).background(Brush.verticalGradient(listOf(item.top,item.bottom)))) {
            if(item.fresh) Text("YENİ",Modifier.align(Alignment.TopEnd).padding(6.dp).clip(CinethosShapes.SmallCard).background(LocalCinethosPalette.current.accent).padding(horizontal=5.dp,vertical=2.dp),color=LocalCinethosPalette.current.background,style = CinethosTypography.Caption,fontWeight=FontWeight.ExtraBold)
            Row(Modifier.align(Alignment.BottomStart).padding(8.dp),verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Rounded.PlayArrow,null,tint=Color.White,modifier=Modifier.size(14.dp)); Spacer(Modifier.width(4.dp))
                Text(item.badge,color=Color.White,style = CinethosTypography.Caption,fontWeight=FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp)); Text(item.title,color=LocalCinethosPalette.current.textPrimary,style = CinethosTypography.LabelMedium,fontWeight=FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp)); Text(item.progress,color=if(item.fresh) LocalCinethosPalette.current.accent else LocalCinethosPalette.current.textSecondary,style = CinethosTypography.Caption)
    }
}

@Composable
private fun HomeMovieCard(
    movie: HomeMovie,
    onClick: () -> Unit,
    onStatus: (DetailWatchState) -> Unit
) {
    CinethosPosterCard(
        item = StandardPosterCardUiModel(
            title = movie.title,
            meta = movie.meta,
            tmdbRating = movie.rating,
            posterUrl = movie.posterUrl,
            posterTop = movie.top,
            posterBottom = movie.bottom,
            tasteMatchPercent = movie.matchPercent,
            isSampleMatchPercent = movie.isSampleMatchPercent,
            status = movie.status
        ),
        onClick = onClick,
        onStatusChange = onStatus
    )
}

@Composable
private fun HomeRankCard(
    movie: HomePoster,
    rank: Int,
    status: DetailWatchState,
    onClick: () -> Unit,
    onStatus: (DetailWatchState) -> Unit
) {
    Box(Modifier.width(174.dp).heightIn(min = 204.dp)) {
        Text(
            "$rank",
            Modifier.align(Alignment.BottomStart),
            style = CinethosTypography.RankNumber,
            color = LocalCinethosPalette.current.accent.copy(.18f),
            letterSpacing = (-2).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false
        )
        CinethosPosterCard(
            item = StandardPosterCardUiModel(
                title = movie.title,
                meta = "Trend #$rank",
                tmdbRating = "",
                posterUrl = movie.posterUrl,
                posterTop = movie.top,
                posterBottom = movie.bottom,
                tasteMatchPercent = movie.matchPercent,
                isSampleMatchPercent = movie.isSampleMatchPercent,
                status = status
            ),
            onClick = onClick,
            onStatusChange = onStatus,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

@Composable
private fun HomeGenreChip(genre:String,selected:Boolean,onClick:()->Unit) {
    val reducedMotion = rememberReducedMotion()
    val bg by animateColorAsState(if(selected) LocalCinethosPalette.current.accent else LocalCinethosPalette.current.surfaceRaised, animationSpec = tween(reducedMotionDurationMillis(reducedMotion, 200)), label="genreBg")
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("home-genre-chip-$genre")
            .clip(CinethosShapes.Chip)
            .background(bg)
            .border(1.dp, if (selected) LocalCinethosPalette.current.accent else LocalCinethosPalette.current.divider, CinethosShapes.Chip)
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 8.dp)
    ) {
        Text(genre,color=if(selected) LocalCinethosPalette.current.background else LocalCinethosPalette.current.textPrimary,style = CinethosTypography.LabelMedium,fontWeight=if(selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
private fun HomeUniverseCard(item:HomeUniverse, onClick: () -> Unit) {
    Box(Modifier.width(228.dp).heightIn(min=92.dp).clip(CinethosShapes.SmallCard).background(Brush.horizontalGradient(listOf(item.top,item.bottom))).border(1.dp,LocalCinethosPalette.current.divider,CinethosShapes.SmallCard).clickable(role = Role.Button, onClick = onClick).padding(CinethosSpacing.Md)) {
        Column(Modifier.align(Alignment.BottomStart)) { Text(item.title,color=Color.White,style=CinethosTypography.CardTitle); Text(item.subtitle,color=Color.White.copy(.78f),style = CinethosTypography.Caption) }
    }
}

@Composable
private fun HomeRecentCard(
    item: HomeRecent,
    status: DetailWatchState,
    onClick: () -> Unit,
    onStatus: (DetailWatchState) -> Unit
) {
    CinethosPosterCard(
        item = StandardPosterCardUiModel(
            title = item.title,
            meta = item.meta,
            tmdbRating = item.rating,
            posterUrl = item.posterUrl,
            posterTop = item.top,
            posterBottom = item.bottom,
            tasteMatchPercent = item.matchPercent,
            isSampleMatchPercent = item.isSampleMatchPercent,
            status = status
        ),
        onClick = onClick,
        onStatusChange = onStatus
    )
}


@Composable
internal fun HomeAmbientWaveDotBackdrop(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val palette = LocalCinethosPalette.current
    val (wavePhase, glowShift) = if (reducedMotion) {
        0f to 0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "homeAmbientWaveDot")
        val animatedWavePhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "homeWavePhase"
        )
        val animatedGlowShift by transition.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "homeGlowShift"
        )
        animatedWavePhase to animatedGlowShift
    }

    Canvas(modifier = modifier.testTag(if (reducedMotion) "home-motion-static" else "home-motion-animated")) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.20f),
                    palette.surface.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * glowShift, h * 0.32f),
                radius = maxOf(w, h) * 0.75f
            )
        )
        val wavePath = Path().apply {
            moveTo(0f, h * 0.55f)
            val step = (w / 24f).coerceAtLeast(12f)
            var x = 0f
            while (x <= w + step) {
                val normX = (x / w.coerceAtLeast(1f)) * 2f * PI.toFloat()
                val y = h * 0.52f + sin(normX + wavePhase) * (h * 0.12f)
                lineTo(x, y)
                x += step
            }
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = wavePath,
            brush = Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent)
            )
        )
        val spacing = 14f
        val dotRadius = 1.35f
        var py = spacing
        while (py < h - spacing * 0.5f) {
            var px = spacing
            while (px < w - spacing * 0.5f) {
                val waveFactor = (sin((px / w.coerceAtLeast(1f)) * 4f + wavePhase) + 1f) * 0.5f
                val alpha = (0.06f + waveFactor * 0.14f).coerceIn(0.05f, 0.22f)
                drawCircle(
                    color = accentColor.copy(alpha = alpha),
                    radius = dotRadius,
                    center = Offset(px, py)
                )
                px += spacing
            }
            py += spacing
        }
    }
}

@Immutable
data class LuckyRecommendation(
    val title: String,
    val genre: String,
    val reason: String,
    val template: String
) {
    fun render(
        titleOverride: String? = null,
        genreOverride: String? = null,
        reasonOverride: String? = null
    ): String {
        val resolvedTitle = titleOverride?.takeIf { it.isNotBlank() } ?: title
        val resolvedGenre = genreOverride?.takeIf { it.isNotBlank() } ?: genre
        val resolvedReason = reasonOverride?.takeIf { it.isNotBlank() } ?: reason

        return template
            .replace("{title}", resolvedTitle)
            .replace("{genre}", resolvedGenre)
            .replace("{reason}", resolvedReason)
    }
}

private val luckyRecommendationGenreTags = mapOf(
    "Mad Max: Fury Road" to setOf("Aksiyon", "Macera", "Bilim Kurgu"),
    "Arrival" to setOf("Bilim Kurgu", "Dram", "Gizem"),
    "Prisoners" to setOf("Gerilim", "Suç", "Gizem", "Dram"),
    "Whiplash" to setOf("Dram", "Müzik"),
    "The Prestige" to setOf("Gizem", "Dram", "Gerilim"),
    "Parasite" to setOf("Dram", "Gerilim", "Komedi"),
    "Oppenheimer" to setOf("Dram", "Biyografi"),
    "Incendies" to setOf("Dram", "Gizem", "Savaş"),
    "Anatomy of a Fall" to setOf("Gerilim", "Dram", "Gizem"),
    "Interstellar" to setOf("Bilim Kurgu", "Dram", "Macera"),
    "Ex Machina" to setOf("Bilim Kurgu", "Gerilim", "Dram"),
    "Nightcrawler" to setOf("Gerilim", "Suç", "Dram"),
    "Severance" to setOf("Gizem", "Bilim Kurgu", "Gerilim"),
    "Dark" to setOf("Gizem", "Bilim Kurgu", "Dram"),
    "Se7en" to setOf("Gerilim", "Suç", "Gizem"),
    "There Will Be Blood" to setOf("Dram"),
    "Knives Out" to setOf("Gizem", "Komedi", "Suç"),
    "Shutter Island" to setOf("Gizem", "Gerilim", "Dram")
)

val luckyRecommendations: List<LuckyRecommendation> = listOf(
    LuckyRecommendation("Mad Max: Fury Road", "Bilim Kurgu", "biraz daha tempolu bir film önermek istiyorum", "Senin için hoşuna gidecek bir şey bulalım. {genre} ilgini düşününce bugün yine aynı türden gitmek yerine {reason}. {title} tam aradığın enerji olabilir."),
    LuckyRecommendation("Arrival", "Bilim Kurgu", "türün daha gizemli tarafına geçelim", "Bugün sana bir film önereceğim. {genre} sevdiğini biliyorum; ama bu kez {reason}. {title}, hem düşündüren hem de etkisi uzun süre kalan bir seçim."),
    LuckyRecommendation("Prisoners", "Gerilim", "türün dışına çıkıp güçlü bir gerilim önereceğim", "Son seçimlerinin ortak noktasında güçlü hikâyeler var gibi. Bu yüzden bugün {reason}. {title}, gerilimi yüksek, kolay kolay akıldan çıkmayan bir film."),
    LuckyRecommendation("Whiplash", "Dram", "biraz dram ve müzikle mola vermeye ne dersin", "Bilim kurgu seviyorsun, bunu göz ardı etmiyorum. Ama bazen sevdiğin türden kısa bir mola iyi gelir. Bugün {reason}? {title} güçlü bir seçenek."),
    LuckyRecommendation("The Prestige", "Gizem", "gizem ve zekâ dolu kurgularla seni biraz daha şaşırtmak istiyorum", "Son zamanlarda izlediklerinde {reason}. Bugün seni bu çizgide tutmak istiyorum. {title}, hem atmosferi hem de o unutulmaz finaliyle tam aradığın sürprizi vadediyor."),
    LuckyRecommendation("Parasite", "Dram", "türler arası geçişleri mükemmel yapan bir başyapıt sunmak istiyorum", "Epik hikâyeler ve güçlü atmosferler senin için vazgeçilmez. Bugün sana {reason}. {title}, hem gerilimi hem de zekice kurgusuyla seni koltuğuna bağlayacak."),
    LuckyRecommendation("Oppenheimer", "Dram", "tarihin en karmaşık zihinlerinden birinin hikâyesini sunuyorum", "Karakter derinliği olan ve seni düşündüren {genre} yapımlarını sevdiğini biliyorum. Bugün sana {reason}. {title}, hem görsel bir şölen hem de felsefi bir sorgulama."),
    LuckyRecommendation("Incendies", "Dram", "biraz daha duygusal ve sarsıcı bir hikâyeye odaklanalım", "Bazen bir yapım sadece izlenmez, yaşanır. Son zamanlarda {reason}. {title}, anlatımı ve vurucu finaliyle zihninden uzun süre çıkmayacak bir {genre}."),
    LuckyRecommendation("Anatomy of a Fall", "Gerilim", "yeni eklenenler arasından öne çıkan bir seçim var", "{reason}. {title}, bir mahkeme salonunu {genre} dolu bir bulmacaya çeviriyor. Gerçeğin tek bir yüzü olmadığını sana kanıtlayacak harika bir senaryo."),
    LuckyRecommendation("Interstellar", "Bilim Kurgu", "uzayın soğukluğunda insan duygularının sıcaklığını arıyorsan rotamızı tekrar çevirelim", "{reason}. Zamanın göreceliğini ve sevginin boyutlarını bu kadar epik anlatmış başka bir {genre} yok; {title} tam bu arayışa karşılık veriyor."),
    LuckyRecommendation("Ex Machina", "Bilim Kurgu", "bugün gerçeklik algını biraz sarsacak bir yapım iyi gider", "{reason}. {title}, az karakterle yüksek zihinsel gerilim kuran, yapay zekâ ve güven temasını {genre} ekseninde çok keskin işleyen bir seçim."),
    LuckyRecommendation("Nightcrawler", "Gerilim", "kafanı tamamen dağıtacak, temposu hiç düşmeyen bir yapım arıyorsan", "{reason}, {title} tam yerine oturur. Hırslı bir dünyanın karanlık tarafını {genre} tonunda, soğukkanlı biçimde anlatıyor."),
    LuckyRecommendation("Severance", "Gizem", "gizemi bölüm bölüm büyüyen bir şey istersen ilk bölümlere dalabilirsin", "Sadece tek bir filme sığmayan, {reason}. {title}, kurumsal sistem ve hafıza ayrımı fikriyle {genre} çizgisini izledikçe daha da derinleştiriyor."),
    LuckyRecommendation("Dark", "Gizem", "zaman kırılmaları ve nedensellik seni içine çekiyorsa", "{reason}, {title} ilk sahnesinden itibaren atmosferiyle kilitliyor. Her ipucunun başka bir düğümü çözdüğü sıkı bir {genre} kurgusu sunuyor."),
    LuckyRecommendation("Se7en", "Gerilim", "yağmurlu, karanlık ve ağır tempolu bir dedektiflik havası istersen", "{reason}, {title} tam geceye göre bir seçim. Karanlık atmosferi ve finaldeki sert kırılmasıyla akılda kalıcı bir {genre} sunuyor."),
    LuckyRecommendation("There Will Be Blood", "Dram", "iki karakter arasındaki zihinsel ve duygusal gerilime odaklanan bir anlatı arıyorsan", "{reason}, {title} güçlü bir seçenek. Hırs ve yalnızlık temasını {genre} çizgisinde sert bir dille işliyor."),
    LuckyRecommendation("Knives Out", "Gizem", "çok ağır bir dram yerine hem zekice yazılmış hem de temposu akıcı bir şey istersen", "{reason}, {title} klasik {genre} kalıbını modern ve keyifli bir dille tersyüz ediyor."),
    LuckyRecommendation("Shutter Island", "Gizem", "sonuna kadar tahmin yürütmek isteyeceğin bir kurgu arıyorsan", "{reason}, {title} atmosferi ve algı oyunlarıyla izlerken ipuçlarını yakalamaya zorlayan güçlü bir {genre} yapımı.")
)

@Composable
private fun HomeLuckyDraw(
    userTopGenre: String? = null,
    onLuckyResultClick: (String) -> Unit = {}
) {
    val recommendations = remember(userTopGenre) {
        if (userTopGenre.isNullOrBlank()) luckyRecommendations
        else luckyRecommendations.filter { recommendation ->
            userTopGenre in (luckyRecommendationGenreTags[recommendation.title] ?: setOf(recommendation.genre))
        }.ifEmpty { luckyRecommendations }
    }
    var conversationIndex by remember(userTopGenre) { mutableIntStateOf(0) }
    val reducedMotion = rememberReducedMotion()
    val current = recommendations[conversationIndex % recommendations.size]

    val renderedText = remember(current) { current.render() }

    val posterPalette = homeRecommendations.firstOrNull { it.title == current.title }
    val posterTop = posterPalette?.top ?: when (current.genre) {
        "Bilim Kurgu" -> Color(0xFF64748B)
        "Gerilim" -> Color(0xFF7F1D1D)
        "Gizem" -> Color(0xFF4C1D95)
        "Dram" -> Color(0xFF92400E)
        else -> Color(0xFF334155)
    }
    val posterBottom = posterPalette?.bottom ?: LocalCinethosPalette.current.background

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = CinethosSpacing.ScreenHorizontal)
            .clip(CinethosShapes.XLarge)
            .background(Brush.verticalGradient(listOf(LocalCinethosPalette.current.surfaceRaised, LocalCinethosPalette.current.cardSurface)))
            .border(1.dp, LocalCinethosPalette.current.divider, CinethosShapes.XLarge)
            .padding(CinethosSpacing.CardPadding)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(LocalCinethosPalette.current.accent.copy(alpha = .14f))
                    .border(1.dp, LocalCinethosPalette.current.accent.copy(alpha = .28f), CircleShape),
                contentAlignment = Alignment.Center
            ) { HomeSparkleIcon(size = 19.dp) }
            Column(Modifier.weight(1f)) {
                Text("Bugün Ne İzlesem?", color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.TitleMedium)
                Text("EDİTÖR SEÇİMİ  ·  ÖRNEK", color = LocalCinethosPalette.current.accent, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                Modifier
                    .width(104.dp)
                    .height(148.dp)
                    .clip(CinethosShapes.SmallCard)
                    .background(Brush.verticalGradient(listOf(posterTop, posterBottom)))
                    .border(1.dp, Color.White.copy(alpha = .12f), CinethosShapes.SmallCard)
                    .clickable(role = Role.Button) { onLuckyResultClick(current.title) }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = .24f), Color.Transparent),
                            center = Offset(size.width * .72f, size.height * .28f),
                            radius = size.width * .82f
                        ),
                        radius = size.width * .82f,
                        center = Offset(size.width * .72f, size.height * .28f)
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = .78f)),
                            startY = size.height * .35f,
                            endY = size.height
                        )
                    )
                }
                Text(
                    "CINETHOS",
                    Modifier.align(Alignment.TopStart).padding(8.dp),
                    color = Color.White.copy(alpha = .76f),
                    style = CinethosTypography.Caption,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
                Column(Modifier.align(Alignment.BottomStart).padding(9.dp)) {
                    Text(
                        current.genre.uppercase(),
                        color = Color.White.copy(alpha = .78f),
                        style = CinethosTypography.Caption,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = .5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        current.title,
                        color = Color.White,
                        style = CinethosTypography.LabelMedium,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(Modifier.weight(1f)) {
                Text("BUGÜNÜN SEÇİMİ", color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold, letterSpacing = .9.sp)
                Spacer(Modifier.height(5.dp))
                Text(
                    current.title,
                    color = LocalCinethosPalette.current.textPrimary,
                    style = CinethosTypography.CardTitle,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(5.dp))
                Text(current.genre, color = LocalCinethosPalette.current.accent, style = CinethosTypography.Caption, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(9.dp))
                Crossfade(
                    targetState = renderedText,
                    animationSpec = tween(reducedMotionDurationMillis(reducedMotion, 350)),
                    label = "luckyReasonFade"
                ) { text ->
                    Text(
                        text = text,
                        color = LocalCinethosPalette.current.textSecondary,
                        style = CinethosTypography.Caption,
                        lineHeight = 16.sp
                    )
                }
                Spacer(Modifier.height(11.dp))
                Row(
                    Modifier
                        .sizeIn(minWidth = CinethosSpacing.TouchTarget, minHeight = 48.dp)
                        .clip(CinethosShapes.Button)
                        .background(LocalCinethosPalette.current.accent)
                        .clickable(role = Role.Button) { onLuckyResultClick(current.title) }
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("Detayları Gör", color = LocalCinethosPalette.current.background, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold)
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = LocalCinethosPalette.current.background, modifier = Modifier.size(13.dp))
                }
            }
        }

        Spacer(Modifier.height(15.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Başka bir öneri", color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.Caption, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .sizeIn(minWidth = CinethosSpacing.TouchTarget, minHeight = 48.dp)
                    .clip(CinethosShapes.Button)
                    .background(LocalCinethosPalette.current.accent.copy(alpha = .14f))
                    .border(1.dp, LocalCinethosPalette.current.accent.copy(alpha = .35f), CinethosShapes.Button)
                    .clickable(role = Role.Button) { conversationIndex = (conversationIndex + 1) % recommendations.size }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HomeSparkleIcon(tint = LocalCinethosPalette.current.accent, size = 14.dp)
                    Text("Yeniden öner", color = LocalCinethosPalette.current.accent, style = CinethosTypography.Caption, fontWeight = FontWeight.Bold)
                }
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
    onLuckyResultClick:(String)->Unit = {},
    onMediaClick: (String) -> Unit = {},
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    val sharedWatchStates by CinethosSharedMediaStateBridge.watchStates.collectAsStateWithLifecycle()
    val movies = remember(sharedWatchStates) {
        homeRecommendations.map { movie ->
            movie.copy(status = sharedWatchStates[movie.title] ?: movie.status)
        }
    }
    var genre by remember { mutableStateOf("Tümü") }
    // Tür eşleşmesi başlık metninden değil, her yapımın açık tür etiketlerinden yapılır.
    // Böylece çoklu türler (ör. Biyografi ve Dram) doğru kategorilerde görünür.
    val seeAllContinueLabel = stringResource(R.string.a11y_continue_watching_see_all)
    val filtered = remember(movies, genre) {
        if (genre == "Tümü") movies else movies.filter { movie ->
            movie.genreTags.any { it.equals(genre, ignoreCase = true) }
        }
    }
    // Seçili türde sonuç yoksa, kullanıcıyı boş bırakmamak için diğer türlerden alternatifler sun.
    val alternativeMovies = remember(movies, genre) {
        if (genre == "Tümü") emptyList() else movies
            .filter { movie -> movie.genreTags.none { it.equals(genre, ignoreCase = true) } }
            .take(6)
    }
    when {
        isLoading -> CinethosStatusPanel(CinethosStatusKind.LOADING, "Ana sayfa hazırlanıyor", "Sana özel seçkiler ve sinema rafları yükleniyor.", modifier.fillMaxSize().padding(CinethosSpacing.Xl))
        errorMessage != null -> CinethosStatusPanel(CinethosStatusKind.ERROR, "Ana sayfa yüklenemedi", errorMessage, modifier.fillMaxSize().padding(CinethosSpacing.Xl), "Yeniden Dene", onRetry)
        homeFeatured.isEmpty() && homeContinue.isEmpty() && movies.isEmpty() && homeTrending.isEmpty() && homeUniverses.isEmpty() && homeRecent.isEmpty() ->
            CinethosStatusPanel(CinethosStatusKind.EMPTY, "Henüz keşfedilecek içerik yok", "Yeni yapımlar eklendiğinde ana sayfan burada dolmaya başlayacak.", modifier.fillMaxSize().padding(CinethosSpacing.Xl))
        else -> CinethosResponsiveRoot(
            modifier = modifier.background(LocalCinethosPalette.current.background).testTag("screen-home"),
            maxContentWidth = CinethosLayout.MaxContentWidth
        ) {
        LazyColumn(modifier = Modifier.fillMaxSize().testTag("home-content-list"), contentPadding=PaddingValues(bottom=28.dp)) {
            item {
                LazyRow(
                    contentPadding=PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),
                    horizontalArrangement=Arrangement.spacedBy(12.dp)
                ) {
                    items(homeFeatured) { featured ->
                        Box(
                            Modifier.fillParentMaxWidth()
                                .clip(CinethosShapes.XLarge)
                                .border(1.dp,LocalCinethosPalette.current.divider,CinethosShapes.XLarge)
                        ) {
                            HomeHero(featured,isSaved=sharedWatchStates[featured.title] == DetailWatchState.WATCHLIST,onDetails={onMediaClick(featured.title)},onSave={CinethosSharedMediaStateBridge.onWatchStateChanged(featured.title,if (sharedWatchStates[featured.title] == DetailWatchState.WATCHLIST) DetailWatchState.NONE else DetailWatchState.WATCHLIST)})
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(20.dp)); HomeSectionTitle("İzlemeye Devam Et", "Tümünü Gör", onSeeAllContinueWatchingClick); Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth()) {
                    LazyRow(contentPadding=PaddingValues(start=16.dp,end=54.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        items(homeContinue){ item ->
                            HomeContinueCard(item) {
                                // Devam kartı yalnızca ayrıntıyı açar; izleme durumu kullanıcı eylemi olmadan değişmez.
                                val mediaTitle = item.title.substringBefore(" • ")
                                onMediaClick(mediaTitle)
                            }
                        }
                    }
                    Box(
                        Modifier.align(Alignment.CenterEnd).padding(end=8.dp)
                            .size(48.dp).clip(CircleShape)
                            .background(LocalCinethosPalette.current.surfaceRaised.copy(alpha=0.94f))
                            .border(1.dp,LocalCinethosPalette.current.divider,CircleShape)
                            .clickable(role = Role.Button, onClick=onSeeAllContinueWatchingClick),
                        contentAlignment=Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ChevronRight,contentDescription=seeAllContinueLabel,tint=LocalCinethosPalette.current.textPrimary)
                    }
                }
            }
            item {
                Spacer(Modifier.height(CinethosSpacing.SectionGap)); HomeSectionTitle("Türlere Göre Keşfet"); Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding=PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),horizontalArrangement=Arrangement.spacedBy(8.dp)) { items(homeGenres){HomeGenreChip(it,genre==it){genre=it}} }
            }
            item {
                Spacer(Modifier.height(CinethosSpacing.SectionGap)); HomeSectionTitle(if(genre=="Tümü") "Sana Özel" else "Sana Özel • $genre","Tümünü Gör",onSeeAllRecommendedClick); Spacer(Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    Column {
                        Box(
                            Modifier.fillMaxWidth().padding(horizontal = CinethosSpacing.ScreenHorizontal, vertical = 18.dp)
                                .clip(CinethosShapes.Large)
                                .background(LocalCinethosPalette.current.cardSurface)
                                .border(1.dp, LocalCinethosPalette.current.divider, CinethosShapes.Large)
                                .padding(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$genre türünde öneri bulunamadı", color = LocalCinethosPalette.current.textPrimary, style = CinethosTypography.BodyMedium, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(6.dp))
                                Text("Seçtiğin türde şu an uygun bir yapım yok. Aşağıdaki farklı türlerden önerilere göz atabilirsin.", color = LocalCinethosPalette.current.textSecondary, style = CinethosTypography.LabelMedium)
                                Spacer(Modifier.height(12.dp))
                                Text("Tüm türleri göster", color = LocalCinethosPalette.current.accent, style = CinethosTypography.LabelMedium, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(CinethosShapes.SmallCard).clickable(role = Role.Button) { genre = "Tümü" }.padding(horizontal = 10.dp, vertical = 7.dp).testTag("home-clear-genre-filter"))
                            }
                        }
                        if (alternativeMovies.isNotEmpty()) {
                            Text(
                                "Bunlara da göz at",
                                Modifier.padding(start = 16.dp, top = 4.dp, bottom = 10.dp),
                                color = LocalCinethosPalette.current.textPrimary,
                                style = CinethosTypography.CardTitle,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(alternativeMovies, key = { it.title }) { movie ->
                                    HomeMovieCard(
                                        movie,
                                        onClick = { onMediaClick(movie.title) }
                                    ) { status ->
                                        CinethosSharedMediaStateBridge.onWatchStateChanged(movie.title, status)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyRow(contentPadding=PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        items(filtered, key = { it.title }) { movie ->
                            HomeMovieCard(movie,onClick={onMediaClick(movie.title)}){status->
                                CinethosSharedMediaStateBridge.onWatchStateChanged(movie.title,status)
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(24.dp)); HomeSectionTitle("Top 10 Trendler"); Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding=PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),horizontalArrangement=Arrangement.spacedBy(14.dp)) { itemsIndexed(homeTrending){index,movie->
                        val status = sharedWatchStates[movie.title] ?: DetailWatchState.NONE
                        HomeRankCard(movie,index+1,status,{onMediaClick(movie.title)}){newStatus->
                            CinethosSharedMediaStateBridge.onWatchStateChanged(movie.title,newStatus)
                        }
                    } }
            }
            item {
                Spacer(Modifier.height(24.dp)); HomeSectionTitle("Sinema Evrenleri","Tümünü Gör",onSeeAllUniversesClick); Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding=PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),horizontalArrangement=Arrangement.spacedBy(10.dp)) { items(homeUniverses){HomeUniverseCard(it,onSeeAllUniversesClick)} }
            }
            item {
                Spacer(Modifier.height(24.dp)); HomeSectionTitle("Yeni Eklenenler","Tümünü Gör",onSeeAllRecentlyAddedClick); Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding=PaddingValues(horizontal = CinethosSpacing.ScreenHorizontal),horizontalArrangement=Arrangement.spacedBy(10.dp)) { items(homeRecent){item->
                        val status = sharedWatchStates[item.title] ?: DetailWatchState.NONE
                        HomeRecentCard(item,status,{onMediaClick(item.title)}){newStatus->
                            CinethosSharedMediaStateBridge.onWatchStateChanged(item.title,newStatus)
                        }
                    } }
            }
            item { Spacer(Modifier.height(32.dp)); HomeLuckyDraw(userTopGenre = genre.takeIf { it != "Tümü" }, onLuckyResultClick = onLuckyResultClick); Spacer(Modifier.height(16.dp)) }
        }
        }
    }
}
