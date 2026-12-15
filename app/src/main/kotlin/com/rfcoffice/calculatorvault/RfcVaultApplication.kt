package com.rfcoffice.calculatorvault

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.rfcoffice.calculatorvault.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Application entry point enforcing automatic vault lock when backgrounded.
 * Developer credit: RFC OFFICE – 2026
 */
class RfcVaultApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private var backgroundedAtMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                backgroundedAtMs = System.currentTimeMillis()
                // Immediately lock the vault when moving to background for maximum privacy
                _vaultUnlocked.value = false
            }

            override fun onStart(owner: LifecycleOwner) {
                if (backgroundedAtMs > 0L) {
                    val elapsedSec = (System.currentTimeMillis() - backgroundedAtMs) / 1000L
                    if (elapsedSec >= container.pinSecurityManager.getAutoLockTimeoutSeconds()) {
                        _vaultUnlocked.value = false
                    }
                }
            }
        })
    }

    fun setVaultUnlocked(unlocked: Boolean) {
        _vaultUnlocked.value = unlocked
    }
}
