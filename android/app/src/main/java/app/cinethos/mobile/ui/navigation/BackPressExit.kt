package app.cinethos.mobile.ui.navigation

/**
 * Ana sayfadaki geri tuşu sözleşmesi.
 *
 * Kural: 1. basış uyarır, 2. basış yine uyarır (uygulama kapanmaz), 3. basış
 * uygulamadan çıkar. Basışlar arasında 2 saniyeden fazla süre geçerse sayaç
 * sıfırlanır ve yeniden uyarıyla başlanır.
 */
class BackPressExitHandler(
    private val windowMs: Long = 2_000L,
    private val now: () -> Long = System::currentTimeMillis
) {
    enum class Outcome { WARN, WARN_AGAIN, EXIT }

    private var presses = 0
    private var lastPressAt = Long.MIN_VALUE

    fun onBack(): Outcome {
        val current = now()
        presses = if (current - lastPressAt > windowMs) 1 else presses + 1
        lastPressAt = current
        return when {
            presses >= 3 -> {
                presses = 0
                Outcome.EXIT
            }
            presses == 2 -> Outcome.WARN_AGAIN
            else -> Outcome.WARN
        }
    }

    fun message(outcome: Outcome): String = when (outcome) {
        Outcome.WARN -> "Çıkmak için tekrar geri tuşuna basın"
        Outcome.WARN_AGAIN -> "Çıkmak için bir kez daha geri tuşuna basın"
        Outcome.EXIT -> ""
    }
}
