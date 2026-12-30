package app.cinethos.mobile.ui.navigation

import app.cinethos.mobile.ui.theme.ShellSizes
import androidx.compose.ui.unit.Dp

/**
 * Faz 3 — HTML modül kayıt defterinin Android karşılığı.
 *
 * Kaynak: `src/app/module-registry.ts`, `src/app/navigation.ts`.
 * Bir modülün "Taşındı" sayılması için route + ekran + veri akışı gerekir;
 * bu dosya yalnızca kimlik, etiket, hedef route ve hazır olma durumunu tutar.
 * Henüz ekranı olmayan modüller `PLANNED` olarak işaretlenir ve navigasyonda
 * tıklanabilir hale getirilmez.
 */
enum class ModuleGroup(val label: String) {
    LIBRARY("Kütüphane ve keşif"),
    ANALYSIS("Analiz"),
    SYSTEM("Sistem")
}

enum class ModuleStatus {
    /** Route, ekran ve veri akışı var. */
    AVAILABLE,

    /** HTML'de var, Android ekranı sonraki fazlarda gelecek. */
    PLANNED
}

data class AppModule(
    val id: String,
    val label: String,
    val description: String,
    val group: ModuleGroup,
    val status: ModuleStatus,
    val route: String? = null
)

object ModuleRegistry {

    /** HTML birincil modül kimlikleriyle birebir eşleşen liste (sıra korunur). */
    val modules: List<AppModule> = listOf(
        AppModule(
            id = "home",
            label = "Ana Sayfa",
            description = "Genel bakış, sayaçlar ve devam edenler",
            group = ModuleGroup.LIBRARY,
            status = ModuleStatus.AVAILABLE,
            route = Routes.HOME
        ),
        AppModule(
            id = "discover",
            label = "Keşfet",
            description = "Katalog, tür ve sıralama filtreleri",
            group = ModuleGroup.LIBRARY,
            status = ModuleStatus.AVAILABLE,
            route = Routes.DISCOVER
        ),
        AppModule(
            id = "list",
            label = "Kütüphanem",
            description = "İzlenenler, izlenecekler ve özel içerikler",
            group = ModuleGroup.LIBRARY,
            status = ModuleStatus.AVAILABLE,
            route = Routes.LIBRARY
        ),
        AppModule(
            id = "taste-map",
            label = "Zevkim",
            description = "Sinema kimliği ve zevk haritası",
            group = ModuleGroup.ANALYSIS,
            status = ModuleStatus.PLANNED
        ),
        AppModule(
            id = "relationships",
            label = "İlişki Keşfi",
            description = "Oyuncu, atmosfer ve evren bağlantıları",
            group = ModuleGroup.ANALYSIS,
            status = ModuleStatus.PLANNED
        ),
        AppModule(
            id = "series",
            label = "Seriler ve Evrenler",
            description = "Seri ilerlemesi ve evren koleksiyonları",
            group = ModuleGroup.ANALYSIS,
            status = ModuleStatus.PLANNED
        ),
        AppModule(
            id = "season-calendar",
            label = "Sezon Takvimi",
            description = "Yaklaşan bölümler ve yayın takvimi",
            group = ModuleGroup.ANALYSIS,
            status = ModuleStatus.PLANNED
        ),
        AppModule(
            id = "operations",
            label = "İşlem Merkezi",
            description = "Arka plan işleri, kuyruk ve içerik zekâsı",
            group = ModuleGroup.SYSTEM,
            status = ModuleStatus.PLANNED
        ),
        AppModule(
            id = "profile",
            label = "Profil",
            description = "Profiller, aktif profil ve tema",
            group = ModuleGroup.SYSTEM,
            status = ModuleStatus.AVAILABLE,
            route = Routes.PROFILE
        ),
        AppModule(
            id = "backup",
            label = "Yedekleme",
            description = "JSON yedekleme, geri yükleme ve birleştirme",
            group = ModuleGroup.SYSTEM,
            status = ModuleStatus.AVAILABLE,
            route = Routes.BACKUP
        ),
        AppModule(
            id = "settings",
            label = "Ayarlar",
            description = "Tema, profil ve katalog durumu",
            group = ModuleGroup.SYSTEM,
            status = ModuleStatus.AVAILABLE,
            route = Routes.SETTINGS
        )
    )

    /** "Daha Fazla" hub'ında gösterilen modüller (dock dışındakiler). */
    val moreHub: List<AppModule> = modules.filterNot { module ->
        TopLevelDestination.entries.any { it.route == module.route }
    }

    fun byId(id: String): AppModule? = modules.firstOrNull { it.id == id }

    fun available(): List<AppModule> = modules.filter { it.status == ModuleStatus.AVAILABLE }
}

/** Kabuk yerleşimi: 840dp ve üzeri raf, altında alt gezinme. */
object AppLayout {
    const val WIDE_BREAKPOINT_DP = 840

    fun useNavigationRail(width: Dp): Boolean = width.value >= WIDE_BREAKPOINT_DP

    fun posterWidthFor(compact: Boolean): Dp = if (compact) ShellSizes.posterSm else ShellSizes.posterMd
}
