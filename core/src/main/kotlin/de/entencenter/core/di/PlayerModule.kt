package de.entencenter.core.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.entencenter.core.data.audio.AudioEffectProcessor
import de.entencenter.core.data.audio.LyricsParser
import de.entencenter.core.data.drm.DrmLicenseClient
import de.entencenter.core.data.drm.DrmSessionManager
import de.entencenter.core.data.m3u.M3uEntryValidator
import de.entencenter.core.data.m3u.M3uParser
import de.entencenter.core.data.m3u.M3uPlaylistRepository
import de.entencenter.core.data.repository.CachedMediaRepository
import de.entencenter.core.data.repository.PlayerRepository
import de.entencenter.core.data.repository.PlayerRepositoryImpl
import de.entencenter.core.data.repository.PlayQueueRepository
import de.entencenter.core.data.repository.WatchlistRepository
import de.entencenter.core.data.subtitle.SubtitleParser
import de.entencenter.core.data.subtitle.SubtitleTrack
import de.entencenter.core.domain.usecase.AddBookmarkUseCase
import de.entencenter.core.domain.usecase.ChangeAudioTrackUseCase
import de.entencenter.core.domain.usecase.ChangeSubtitleTrackUseCase
import de.entencenter.core.domain.usecase.CaptureScreenshotUseCase
import de.entencenter.core.domain.usecase.EndlessMixUseCase
import de.entencenter.core.domain.usecase.PlayMediaUseCase
import de.entencenter.core.domain.usecase.RotateVideoUseCase
import de.entencenter.core.domain.usecase.SeekMediaUseCase
import de.entencenter.core.domain.usecase.SetCrossfadeUseCase
import de.entencenter.core.domain.usecase.SetEqualizerUseCase
import de.entencenter.core.domain.usecase.SetPlaybackSpeedUseCase
import de.entencenter.core.domain.usecase.SetReplayGainUseCase
import de.entencenter.core.domain.usecase.SkipIntroUseCase
import de.entencenter.core.domain.usecase.StopMediaUseCase
import de.entencenter.core.domain.usecase.ToggleSleepTimerUseCase
import de.entencenter.core.player.BookmarkManager
import de.entencenter.core.player.ChapterLoader
import de.entencenter.core.player.ExoPlayerWrapper
import de.entencenter.core.player.IntroSkipDetector
import de.entencenter.core.player.MediaSourceFactory
import de.entencenter.core.player.PlayerEventListener
import de.entencenter.core.player.ScreenshotHelper
import de.entencenter.core.player.TrackSelectorConfig
import de.entencenter.core.player.VideoEnhancementFilter
import de.entencenter.core.player.VideoRotationHelper
import de.entencenter.core.service.AudioFocusHandler
import de.entencenter.core.service.PlayerConnection
import de.entencenter.core.service.PipController
import de.entencenter.core.service.SmartHomeSleepTimerIntegration
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PlayerModule {

    @Binds
    @Singleton
    fun bindPlayerRepository(impl: PlayerRepositoryImpl): PlayerRepository

    @Provides
    @Singleton
    fun provideMediaSourceFactory(
        @ApplicationContext context: Context
    ): MediaSourceFactory = MediaSourceFactory(context)

    @Provides
    @Singleton
    fun provideTrackSelectorConfig(): TrackSelectorConfig = TrackSelectorConfig()

    @Provides
    @Singleton
    fun providePlayerEventListener(
        playerRepository: PlayerRepository
    ): PlayerEventListener = PlayerEventListener(playerRepository)

    @Provides
    @Singleton
    fun provideExoPlayerWrapper(
        @ApplicationContext context: Context,
        mediaSourceFactory: MediaSourceFactory,
        trackSelectorConfig: TrackSelectorConfig,
        playerEventListener: PlayerEventListener
    ): ExoPlayerWrapper = ExoPlayerWrapper(
        context = context,
        mediaSourceFactory = mediaSourceFactory,
        trackSelectorConfig = trackSelectorConfig,
        eventListener = playerEventListener
    )

    @Provides
    @Singleton
    fun provideChapterLoader(
        @ApplicationContext context: Context
    ): ChapterLoader = ChapterLoader(context)

    @Provides
    @Singleton
    fun provideBookmarkManager(
        playerRepository: PlayerRepository
    ): BookmarkManager = BookmarkManager(playerRepository)

    @Provides
    @Singleton
    fun provideIntroSkipDetector(): IntroSkipDetector = IntroSkipDetector()

    @Provides
    @Singleton
    fun provideVideoEnhancementFilter(
        @ApplicationContext context: Context
    ): VideoEnhancementFilter = VideoEnhancementFilter(context)

    @Provides
    @Singleton
    fun provideVideoRotationHelper(): VideoRotationHelper = VideoRotationHelper()

    @Provides
    @Singleton
    fun provideScreenshotHelper(
        @ApplicationContext context: Context
    ): ScreenshotHelper = ScreenshotHelper(context)

    @Provides
    @Singleton
    fun providePlayerConnection(
        @ApplicationContext context: Context
    ): PlayerConnection = PlayerConnection(context)

    @Provides
    @Singleton
    fun provideAudioFocusHandler(
        @ApplicationContext context: Context
    ): AudioFocusHandler = AudioFocusHandler(context)

    @Provides
    @Singleton
    fun providePipController(
        @ApplicationContext context: Context
    ): PipController = PipController(context)

    @Provides
    @Singleton
    fun provideSmartHomeSleepTimerIntegration(): SmartHomeSleepTimerIntegration = SmartHomeSleepTimerIntegration()

    @Provides
    @Singleton
    fun provideDrmLicenseClient(
        @ApplicationContext context: Context
    ): DrmLicenseClient = DrmLicenseClient(context)

    @Provides
    @Singleton
    fun provideDrmSessionManager(
        drmLicenseClient: DrmLicenseClient
    ): DrmSessionManager = DrmSessionManager(drmLicenseClient)

    @Provides
    @Singleton
    fun provideAudioEffectProcessor(
        @ApplicationContext context: Context
    ): AudioEffectProcessor = AudioEffectProcessor(context)

    @Provides
    @Singleton
    fun provideLyricsParser(): LyricsParser = LyricsParser()

    @Provides
    @Singleton
    fun provideSubtitleParser(): SubtitleParser = SubtitleParser()

    @Provides
    @Singleton
    fun provideSubtitleTrack(): SubtitleTrack = SubtitleTrack()

    @Provides
    @Singleton
    fun provideM3uParser(): M3uParser = M3uParser()

    @Provides
    @Singleton
    fun provideM3uEntryValidator(): M3uEntryValidator = M3uEntryValidator()

    @Provides
    @Singleton
    fun provideM3uPlaylistRepository(
        @ApplicationContext context: Context
    ): M3uPlaylistRepository = M3uPlaylistRepository(context)

    @Provides
    @Singleton
    fun providePlayMediaUseCase(
        exoPlayerWrapper: ExoPlayerWrapper,
        mediaSourceFactory: MediaSourceFactory
    ): PlayMediaUseCase = PlayMediaUseCase(exoPlayerWrapper, mediaSourceFactory)

    @Provides
    @Singleton
    fun provideStopMediaUseCase(
        exoPlayerWrapper: ExoPlayerWrapper
    ): StopMediaUseCase = StopMediaUseCase(exoPlayerWrapper)

    @Provides
    @Singleton
    fun provideSeekMediaUseCase(
        exoPlayerWrapper: ExoPlayerWrapper
    ): SeekMediaUseCase = SeekMediaUseCase(exoPlayerWrapper)

    @Provides
    @Singleton
    fun provideChangeAudioTrackUseCase(
        exoPlayerWrapper: ExoPlayerWrapper
    ): ChangeAudioTrackUseCase = ChangeAudioTrackUseCase(exoPlayerWrapper)

    @Provides
    @Singleton
    fun provideChangeSubtitleTrackUseCase(
        exoPlayerWrapper: ExoPlayerWrapper
    ): ChangeSubtitleTrackUseCase = ChangeSubtitleTrackUseCase(exoPlayerWrapper)

    @Provides
    @Singleton
    fun provideSetPlaybackSpeedUseCase(
        exoPlayerWrapper: ExoPlayerWrapper
    ): SetPlaybackSpeedUseCase = SetPlaybackSpeedUseCase(exoPlayerWrapper)

    @Provides
    @Singleton
    fun provideAddBookmarkUseCase(
        bookmarkManager: BookmarkManager
    ): AddBookmarkUseCase = AddBookmarkUseCase(bookmarkManager)

    @Provides
    @Singleton
    fun provideSkipIntroUseCase(
        introSkipDetector: IntroSkipDetector,
        exoPlayerWrapper: ExoPlayerWrapper
    ): SkipIntroUseCase = SkipIntroUseCase(introSkipDetector, exoPlayerWrapper)

    @Provides
    @Singleton
    fun provideToggleSleepTimerUseCase(
        @ApplicationContext context: Context
    ): ToggleSleepTimerUseCase = ToggleSleepTimerUseCase(context)

    @Provides
    @Singleton
    fun provideSetEqualizerUseCase(
        audioEffectProcessor: AudioEffectProcessor
    ): SetEqualizerUseCase = SetEqualizerUseCase(audioEffectProcessor)

    @Provides
    @Singleton
    fun provideSetCrossfadeUseCase(
        audioEffectProcessor: AudioEffectProcessor
    ): SetCrossfadeUseCase = SetCrossfadeUseCase(audioEffectProcessor)

    @Provides
    @Singleton
    fun provideSetReplayGainUseCase(
        audioEffectProcessor: AudioEffectProcessor
    ): SetReplayGainUseCase = SetReplayGainUseCase(audioEffectProcessor)

    @Provides
    @Singleton
    fun provideCaptureScreenshotUseCase(
        screenshotHelper: ScreenshotHelper
    ): CaptureScreenshotUseCase = CaptureScreenshotUseCase(screenshotHelper)

    @Provides
    @Singleton
    fun provideRotateVideoUseCase(
        videoRotationHelper: VideoRotationHelper,
        exoPlayerWrapper: ExoPlayerWrapper
    ): RotateVideoUseCase = RotateVideoUseCase(videoRotationHelper, exoPlayerWrapper)

    @Provides
    @Singleton
    fun provideEndlessMixUseCase(
        playQueueRepository: PlayQueueRepository,
        watchlistRepository: WatchlistRepository,
        cachedMediaRepository: CachedMediaRepository
    ): EndlessMixUseCase = EndlessMixUseCase(playQueueRepository, watchlistRepository, cachedMediaRepository)
}
