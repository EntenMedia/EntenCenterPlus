package de.entencenter.core.di

import android.content.Context
import dagger.Module
import dagger.Provides
import de.entencenter.core.data.livetv.model.ChannelProvider
import de.entencenter.core.data.livetv.model.ProviderRegistry
import de.entencenter.core.data.livetv.provider.ArdChannelProvider
import de.entencenter.core.data.livetv.provider.JoynChannelProvider
import de.entencenter.core.data.livetv.provider.M3uChannelProvider
import de.entencenter.core.data.livetv.provider.PlutoTvChannelProvider
import de.entencenter.core.data.livetv.provider.XiaomiTvPlusChannelProvider
import de.entencenter.core.data.livetv.provider.ZattooChannelProvider
import de.entencenter.core.data.livetv.provider.ZdfChannelProvider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LiveTvProviderModule {

    @Provides
    @Singleton
    fun provideArdChannelProvider(context: Context): ChannelProvider =
        ArdChannelProvider(context)

    @Provides
    @Singleton
    fun provideZdfChannelProvider(context: Context): ChannelProvider =
        ZdfChannelProvider(context)

    @Provides
    @Singleton
    fun providePlutoTvChannelProvider(context: Context): ChannelProvider =
        PlutoTvChannelProvider(context)

    @Provides
    @Singleton
    fun provideJoynChannelProvider(context: Context): ChannelProvider =
        JoynChannelProvider(context)

    @Provides
    @Singleton
    fun provideZattooChannelProvider(context: Context): ChannelProvider =
        ZattooChannelProvider(context)

    @Provides
    @Singleton
    fun provideXiaomiTvPlusChannelProvider(context: Context): ChannelProvider =
        XiaomiTvPlusChannelProvider(context)

    @Provides
    @Singleton
    fun provideM3uChannelProvider(context: Context): ChannelProvider =
        M3uChannelProvider(context)

    @Provides
    @Singleton
    fun provideProviderRegistry(
        ard: ArdChannelProvider,
        zdf: ZdfChannelProvider,
        pluto: PlutoTvChannelProvider,
        joyn: JoynChannelProvider,
        zattoo: ZattooChannelProvider,
        xiaomi: XiaomiTvPlusChannelProvider,
        m3u: M3uChannelProvider
    ): ProviderRegistry {
        return ProviderRegistry().apply {
            register(ard)
            register(zdf)
            register(pluto)
            register(joyn)
            register(zattoo)
            register(xiaomi)
            register(m3u)
        }
    }
}
