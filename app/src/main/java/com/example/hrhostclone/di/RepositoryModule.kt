package com.example.hrhostclone.di

import com.example.hrhostclone.data.config.ConfigRepository
import com.example.hrhostclone.data.config.SharedPreferencesConfigRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import com.example.hrhostclone.data.model.ModelRepository
import com.example.hrhostclone.data.model.PrivateStorageModelRepository

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindConfigRepository(implementation: SharedPreferencesConfigRepository): ConfigRepository

    @Binds
    @Singleton
    abstract fun bindModelRepository(implementation: PrivateStorageModelRepository): ModelRepository
}
