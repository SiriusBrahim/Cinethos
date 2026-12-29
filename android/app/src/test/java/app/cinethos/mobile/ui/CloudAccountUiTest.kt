package app.cinethos.mobile.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cinethos.mobile.data.cloud.CloudAccountGateway
import app.cinethos.mobile.data.cloud.CloudAccountSnapshot
import app.cinethos.mobile.data.cloud.CloudAuthResult
import app.cinethos.mobile.data.cloud.CloudRecord
import app.cinethos.mobile.data.cloud.CloudSyncConflict
import app.cinethos.mobile.data.cloud.CloudSyncReport
import app.cinethos.mobile.data.local.entity.ProfileEntity
import app.cinethos.mobile.ui.screens.CloudAccountScreen
import app.cinethos.mobile.ui.theme.CinethosTheme
import app.cinethos.mobile.ui.theme.ThemeMode
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w360dp-h960dp-xhdpi")
class CloudAccountUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val profileA = ProfileEntity("PROFILE-A", "Ana Profil", "2026-01-01T00:00:00Z", "{}", false, 3)
    private val profileB = ProfileEntity("PROFILE-B", "İkinci Profil", "2026-01-02T00:00:00Z", "{}", false, 3)

    private fun render(fake: FakeCloudAccountGateway, profiles: List<ProfileEntity> = listOf(profileA, profileB)) {
        compose.setContent {
            CinethosTheme(ThemeMode.DARK) {
                CloudAccountScreen(gateway = fake, profiles = profiles, activeProfileId = profileA.profileId)
            }
        }
    }

    @Test
    fun notConfiguredHidesAuthForm() {
        val fake = FakeCloudAccountGateway(CloudAccountSnapshot(configured = false))
        render(fake)
        compose.waitForIdle()
        compose.onNodeWithTag("cloud_not_configured").assertIsDisplayed()
        compose.onNodeWithTag("cloud_email_field").assertDoesNotExist()
    }

    @Test
    fun signInRequiresEmailAndEightCharacterPasswordThenUpdatesStatus() {
        val fake = FakeCloudAccountGateway(CloudAccountSnapshot(configured = true, signedIn = false))
        fake.afterSignIn = CloudAccountSnapshot(
            configured = true, signedIn = true, email = "test@example.test", userId = "user-1",
            linkedProfileIds = setOf("PROFILE-A"), pendingCount = 0
        )
        render(fake)
        compose.waitForIdle()
        compose.onNodeWithTag("cloud_sign_in_button").assertIsNotEnabled()
        compose.onNodeWithTag("cloud_email_field").performTextInput("test@example.test")
        compose.onNodeWithTag("cloud_password_field").performTextInput("password123")
        compose.waitForIdle()
        compose.onNodeWithTag("cloud_sign_in_button").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("cloud_account_status").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(listOf("test@example.test" to "password123"), fake.signInCalls)
        compose.onNodeWithTag("cloud_account_status").assertIsDisplayed()
    }

    @Test
    fun signUpCanShowVerificationRequiredMessage() {
        val fake = FakeCloudAccountGateway(CloudAccountSnapshot(configured = true, signedIn = false))
        fake.signUpResult = CloudAuthResult(null, true)
        render(fake)
        compose.waitForIdle()
        compose.onNodeWithTag("cloud_sign_up_tab").performClick()
        compose.onNodeWithTag("cloud_email_field").performTextInput("new@example.test")
        compose.onNodeWithTag("cloud_password_field").performTextInput("password123")
        compose.onNodeWithTag("cloud_sign_up_button").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("cloud_message").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(listOf("new@example.test" to "password123"), fake.signUpCalls)
        compose.onNodeWithTag("cloud_resend_verification_button").assertIsDisplayed()
    }

    @Test
    fun signedInScreenShowsStatusAndManualSyncRuns() {
        val fake = FakeCloudAccountGateway(
            CloudAccountSnapshot(
                configured = true, signedIn = true, email = "test@example.test", userId = "user-1",
                linkedProfileIds = setOf("PROFILE-A"), lastSyncAt = "2026-06-01T10:00:00Z", pendingCount = 2
            )
        )
        fake.syncReport = CloudSyncReport(ok = true, pulled = 2, pushed = 1, conflicts = emptyList(), retryable = false)
        render(fake)
        compose.waitForIdle()
        compose.onNodeWithTag("cloud_account_status").assertIsDisplayed()
        compose.onNodeWithTag("cloud_sync_button").performClick()
        compose.waitUntil(5_000) { fake.syncCalls == 1 }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("cloud_message").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(fake.syncCalls == 1)
        compose.onNodeWithTag("cloud_message").assertIsDisplayed()
    }

    @Test
    fun remoteProfileDiscoveryRequiresExplicitImport() {
        val fake = FakeCloudAccountGateway(
            CloudAccountSnapshot(
                configured = true, signedIn = true, email = "test@example.test", userId = "user-1",
                linkedProfileIds = setOf("PROFILE-A")
            )
        )
        fake.remoteProfiles = listOf(
            app.cinethos.mobile.data.cloud.CloudRemoteProfile("PROFILE-R", "Uzak Profil", "2026-06-01T00:00:00Z")
        )
        render(fake)
        compose.waitForIdle()
        compose.onNodeWithTag("cloud_screen").performScrollToNode(hasTestTag("cloud_discover_remote"))
        compose.onNodeWithTag("cloud_discover_remote").performClick()
        compose.waitUntil(5_000) { fake.discoverCalls == 1 }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("cloud_remote_PROFILE-R").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("cloud_import_remote_PROFILE-R").performClick()
        compose.waitUntil(5_000) { fake.importCalls == listOf("PROFILE-R") }
        assertEquals(listOf("PROFILE-R"), fake.importCalls)
    }

    @Test
    fun profileLinkToggleAndConflictResolutionCallGateway() {
        val remote = CloudRecord(
            "PROFILE-A:item:movie:10", "PROFILE-A", "item", "movie:10", 2,
            "2026-03-15T00:00:00Z", null, "device-b", JSONObject().put("title", "Remote").put("status", "watching")
        )
        val conflict = CloudSyncConflict(
            "PROFILE-A:item:movie:10", "both-modified",
            remote.copy(revision = 2, payload = JSONObject().put("title", "Local").put("status", "completed")),
            remote
        )
        val fake = FakeCloudAccountGateway(
            CloudAccountSnapshot(
                configured = true, signedIn = true, email = "test@example.test", userId = "user-1",
                linkedProfileIds = setOf("PROFILE-A"), conflicts = listOf(conflict)
            )
        )
        render(fake)
        compose.waitForIdle()

        compose.onNodeWithTag("cloud_screen").performScrollToNode(hasTestTag("cloud_profile_PROFILE-B"))
        compose.onNodeWithTag("cloud_profile_PROFILE-B").performClick()
        compose.waitUntil(5_000) { fake.linkChanges.isNotEmpty() }
        assertEquals("PROFILE-B" to true, fake.linkChanges.single())

        compose.onNodeWithTag("cloud_screen").performScrollToNode(hasTestTag("cloud_resolve_local_${conflict.id}"))
        compose.onNodeWithTag("cloud_resolve_local_${conflict.id}").performClick()
        compose.waitUntil(5_000) { fake.resolved.isNotEmpty() }
        assertEquals(listOf(conflict.id to true), fake.resolved)
    }
}

private class FakeCloudAccountGateway(initial: CloudAccountSnapshot) : CloudAccountGateway {
    var state: CloudAccountSnapshot = initial
    var afterSignIn: CloudAccountSnapshot? = null
    var signUpResult = CloudAuthResult(null, true)
    var syncReport = CloudSyncReport(ok = true, pulled = 0, pushed = 0, conflicts = emptyList(), retryable = false)
    val signInCalls = mutableListOf<Pair<String, String>>()
    val signUpCalls = mutableListOf<Pair<String, String>>()
    val linkChanges = mutableListOf<Pair<String, Boolean>>()
    val resolved = mutableListOf<Pair<String, Boolean>>()
    var remoteProfiles: List<app.cinethos.mobile.data.cloud.CloudRemoteProfile> = emptyList()
    val importCalls = mutableListOf<String>()
    var discoverCalls = 0
    var syncCalls = 0

    override suspend fun snapshot(): CloudAccountSnapshot = state
    override suspend fun signUp(email: String, password: String): CloudAuthResult {
        signUpCalls += email to password
        return signUpResult
    }
    override suspend fun signIn(email: String, password: String) {
        signInCalls += email to password
        afterSignIn?.let { state = it }
    }
    override suspend fun signOut() {
        state = state.copy(signedIn = false, email = null, userId = null, linkedProfileIds = emptySet(), conflicts = emptyList())
    }
    override suspend fun requestPasswordReset(email: String) = Unit
    override suspend fun resendVerification(email: String) = Unit
    override suspend fun sync(): CloudSyncReport {
        syncCalls += 1
        state = state.copy(pendingCount = 0, conflicts = syncReport.conflicts)
        return syncReport
    }
    override suspend fun setProfileLinked(profileId: String, linked: Boolean) {
        linkChanges += profileId to linked
        state = state.copy(
            linkedProfileIds = if (linked) state.linkedProfileIds + profileId else state.linkedProfileIds - profileId
        )
    }
    override suspend fun discoverRemoteProfiles(): List<app.cinethos.mobile.data.cloud.CloudRemoteProfile> {
        discoverCalls += 1
        return remoteProfiles
    }
    override suspend fun importRemoteProfile(profileId: String): CloudSyncReport {
        importCalls += profileId
        remoteProfiles = remoteProfiles.filterNot { it.profileId == profileId }
        state = state.copy(linkedProfileIds = state.linkedProfileIds + profileId)
        return CloudSyncReport(ok = true, pulled = 2, pushed = 0, conflicts = emptyList(), retryable = false)
    }
    override suspend fun resolveConflict(recordId: String, keepLocal: Boolean): CloudSyncReport {
        resolved += recordId to keepLocal
        state = state.copy(conflicts = state.conflicts.filterNot { it.id == recordId })
        return CloudSyncReport(ok = true, pulled = if (keepLocal) 0 else 1, pushed = if (keepLocal) 1 else 0, conflicts = state.conflicts, retryable = false)
    }
}
