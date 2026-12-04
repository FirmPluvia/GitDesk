package com.gitdrop.app.di

import com.gitdrop.app.data.repository.AuthRepositoryImpl
import com.gitdrop.app.data.repository.GitHubRepositoryImpl
import com.gitdrop.app.domain.repository.AuthRepository
import com.gitdrop.app.domain.repository.GitHubRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindGitHubRepository(impl: GitHubRepositoryImpl): GitHubRepository
}
