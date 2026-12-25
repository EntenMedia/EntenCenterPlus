package de.entencenter.core.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.entencenter.core.data.audio.AudioEffectProcessor
import de.entencenter.core.data.audio.EqualizerSettings
import de.entencenter.core.data.audio.LyricsParser
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AudioModule {

    @Provides
    @Singleton
    fun provideEqualizerSettings(): EqualizerSettings {
        return EqualizerSettings()
    }

    @Provides
    @Singleton
    fun provideAudioEffectProcessor(
        @ApplicationContext context: Context,
        equalizerSettings: EqualizerSettings
    ): AudioEffectProcessor {
        return AudioEffectProcessor(context, equalizerSettings)
    }

    @Provides
    @Singleton
    fun provideLyricsParser(): LyricsParser {
        return LyricsParser()
    }
}
