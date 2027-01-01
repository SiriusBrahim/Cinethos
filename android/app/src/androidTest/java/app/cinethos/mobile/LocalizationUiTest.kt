package app.cinethos.mobile

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cinethos.mobile.taste.TasteMatchTier
import app.cinethos.mobile.taste.titleRes
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class LocalizationUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun localizedContext(locale: Locale): Context {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val localizedConfiguration = Configuration(base.resources.configuration).apply {
            setLocale(locale)
        }
        val localizedResources = base.createConfigurationContext(localizedConfiguration).resources
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = localizedResources
            override fun getApplicationContext(): Context = this
        }
    }

    @Test
    fun watchStateLabelsAndCombinedDescriptionFollowSelectedLanguage() {
        val englishContext = localizedContext(Locale.ENGLISH)
        val turkishContext = localizedContext(Locale.forLanguageTag("tr-TR"))
        var useTurkish by mutableStateOf(false)

        composeRule.setContent {
            val context = if (useTurkish) turkishContext else englishContext
            CompositionLocalProvider(
                LocalContext provides context,
                LocalConfiguration provides Configuration(context.resources.configuration)
            ) {
                Column {
                    DetailWatchState.entries.forEach { state ->
                        Text(
                            text = state.localizedLabel(),
                            modifier = Modifier.testTag("watch-label-${state.name}")
                        )
                        Text(
                            text = stringResource(R.string.a11y_watch_state, state.localizedLabel()),
                            modifier = Modifier.testTag("watch-description-${state.name}")
                        )
                    }
                    LibraryWatchStatus.entries.forEach { status ->
                        Text(
                            text = status.localizedLabel(),
                            modifier = Modifier.testTag("library-status-${status.name}")
                        )
                    }
                    SeriesEntryStatus.entries.forEach { status ->
                        Text(
                            text = status.localizedLabel(),
                            modifier = Modifier.testTag("series-status-${status.name}")
                        )
                    }
                    TasteMatchTier.entries.forEach { tier ->
                        Text(
                            text = stringResource(tier.titleRes()),
                            modifier = Modifier.testTag("tier-${tier.name}")
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("watch-label-NONE").assertTextEquals("Set watch status")
        composeRule.onNodeWithTag("watch-label-WATCHING").assertTextEquals("Watching")
        composeRule.onNodeWithTag("watch-description-WATCHING").assertTextEquals("Watch status: Watching")
        composeRule.onNodeWithTag("library-status-WATCHED").assertTextEquals("Watched")
        composeRule.onNodeWithTag("series-status-PLANNED").assertTextEquals("Watchlist")
        composeRule.onNodeWithTag("tier-SIGNATURE").assertTextEquals("Signature Taste")

        composeRule.runOnIdle { useTurkish = true }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("watch-label-NONE").assertTextEquals("İzleme Durumu Belirle")
        composeRule.onNodeWithTag("watch-label-WATCHLIST").assertTextEquals("İzlenecekler")
        composeRule.onNodeWithTag("watch-label-WATCHING").assertTextEquals("İzleniyor")
        composeRule.onNodeWithTag("watch-label-WATCHED").assertTextEquals("İzlendi")
        composeRule.onNodeWithTag("watch-description-WATCHING").assertTextEquals("İzleme durumu: İzleniyor")
        composeRule.onNodeWithTag("library-status-WATCHED").assertTextEquals("İzlendi")
        composeRule.onNodeWithTag("series-status-PLANNED").assertTextEquals("İzlenecek")
        composeRule.onNodeWithTag("tier-SIGNATURE").assertTextEquals("Tam Zevk İmzası")
    }
}
