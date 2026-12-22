package com.hdplayer.app.di

import com.hdplayer.app.BuildConfig
import com.hdplayer.feature.updater.TrustedPublicKey
import com.hdplayer.feature.updater.UpdateConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FlavorUpdaterModule {
    private val json = Json { ignoreUnknownKeys = false }

    @Provides
    @Singleton
    fun provideUpdateConfig(): UpdateConfig {
        val keys = runCatching {
            json.decodeFromString(
                ListSerializer(TrustedPublicKey.serializer()),
                BuildConfig.UPDATER_PUBLIC_KEYS_JSON,
            )
        }.getOrDefault(emptyList())

        return UpdateConfig(
            applicationId = BuildConfig.APPLICATION_ID,
            installedVersionName = BuildConfig.VERSION_NAME,
            installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
            githubOwner = BuildConfig.GITHUB_OWNER,
            githubRepo = BuildConfig.GITHUB_REPO,
            trustedPublicKeys = keys,
            inAppInstallEnabled = BuildConfig.IN_APP_INSTALL_ENABLED,
        )
    }
}
