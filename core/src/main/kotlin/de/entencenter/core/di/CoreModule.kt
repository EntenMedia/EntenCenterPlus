package de.entencenter.core.di

import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.WorkerFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.entencenter.core.network.NasClient
import de.entencenter.core.security.CredentialStore
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CoreModule {

    @Provides
    @Singleton
    fun provideCredentialStore(
        @ApplicationContext context: Context
    ): CredentialStore = CredentialStore.getInstance(context)

    @Provides
    @Singleton
    fun provideNasClient(
        @ApplicationContext context: Context,
        credentialStore: CredentialStore
    ): NasClient = NasClient(context, credentialStore)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class CoreBindingsModule {

    @Binds
    abstract fun bindWorkerFactory(
        hiltWorkerFactory: HiltWorkerFactory
    ): WorkerFactory
}
