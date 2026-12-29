package app.cinethos.mobile.data.cloud

import app.cinethos.mobile.BuildConfig

object CloudGatewayFactory {
    fun createOrNull(): SupabaseCloudGateway? {
        val url = BuildConfig.SUPABASE_URL.trim()
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (url.isBlank() || anonKey.isBlank()) return null
        return SupabaseCloudGateway(url, anonKey)
    }
}
