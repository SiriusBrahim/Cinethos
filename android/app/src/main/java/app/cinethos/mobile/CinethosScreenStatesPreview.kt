package app.cinethos.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Preview(showBackground = true, backgroundColor = 0xFF0A0C12, widthDp = 360, heightDp = 820)
@Composable
private fun CinethosStatusStatesPreview() {
    CinethosTheme(palette = resolveCinethosPalette(CinethosThemeSettings(), systemIsDark = true)) {
        Column(
            modifier = Modifier.background(LocalCinethosPalette.current.background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CinethosStatusPanel(
                CinethosStatusKind.LOADING,
                "İçerikler yükleniyor",
                "Kişisel sinema rafın hazırlanıyor.",
                Modifier.fillMaxWidth()
            )
            CinethosStatusPanel(
                CinethosStatusKind.EMPTY,
                "Henüz içerik yok",
                "İzleme listene yapımlar ekledikçe burada görünecek.",
                Modifier.fillMaxWidth()
            )
            CinethosStatusPanel(
                CinethosStatusKind.ERROR,
                "Bir sorun oluştu",
                "İçerik şu anda yüklenemiyor. Biraz sonra tekrar deneyebilirsin.",
                Modifier.fillMaxWidth(),
                "Yeniden Dene",
                {}
            )
            CinethosImageFallback(
                "Dune: Part Two",
                Modifier.fillMaxWidth().size(width = 150.dp, height = 180.dp),
                Color(0xFF51436E),
                Color(0xFF151B29)
            )
        }
    }
}
