package com.hdplayer.app.di

import com.hdplayer.core.common.update.UpdateChecker
import com.hdplayer.core.common.update.UpdateUiState
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Singleton

/** No-op UpdateChecker for the offline / Play flavor (zero INTERNET, zero REQUEST_INSTALL_PACKAGES). */
private object NoOpUpdateChecker : UpdateChecker {
    override val isSupported: Boolean = false
    override val state: StateFlow<UpdateUiState> = MutableStateFlow(UpdateUiState(isFeatureAvailable = false))
    override fun checkForUpdates(manual: Boolean) = Unit
    override fun setBetaChannelEnabled(enabled: Boolean) = Unit
    override fun setAutoCheckEnabled(enabled: Boolean) = Unit
    override fun startDownload() = Unit
    override fun cancelDownload() = Unit
    override fun retryDownload() = Unit
    override fun requestInstall() = Unit
    override fun cleanupStaleDownloads() = Unit
}

@Module
@InstallIn(SingletonComponent::class)
object FlavorUpdaterModule {
    @Provides
    @Singleton
    fun provideUpdateChecker(): UpdateChecker = NoOpUpdateChecker
}
