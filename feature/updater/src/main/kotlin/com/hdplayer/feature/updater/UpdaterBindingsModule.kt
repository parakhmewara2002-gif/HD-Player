package com.hdplayer.feature.updater

import com.hdplayer.core.common.update.UpdateChecker
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class UpdaterBindingsModule {
    @Binds
    @Singleton
    abstract fun bindUpdateChecker(impl: GitHubUpdateChecker): UpdateChecker
}
