package de.entencenter.core.data.repository

import android.content.Context
import de.entencenter.core.data.local.dao.MediaMetadataDao
import de.entencenter.core.data.model.Genre
import de.entencenter.core.data.model.MediaCategory
import de.entencenter.core.data.model.MediaItem
import de.entencenter.core.data.model.MediaMetadata
import de.entencenter.core.data.model.SearchResult
import de.entencenter.core.data.model.Trailer
import de.entencenter.core.data.metadata.MetadataAggregator
import de.entencenter.core.data.metadata.TmdbClient
import de.entencenter.core.data.metadata.ItunesClient
import de.entencenter.core.data.metadata.TvmazeClient
import de.entencenter.core.data.metadata.WikipediaClient
import de.entencenter.core.data.metadata.TrailerClient
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private data class SearchResultItem(
    val id: String,
    val title: String,
    val category: MediaCategory,
    val year: Int?,
    val rating: Float?,
    val posterUrl: String?,
    val backdropUrl: String?,
    val overview: String?
)

@Singleton
class MetadataRepositoryImpl @Inject constructor(
    private val mediaMetadataDao: MediaMetadataDao,
    private val tmdbClient: TmdbClient,
    private val itunesClient: ItunesClient,
    private val tvmazeClient: TvmazeClient,
    private val wikipediaClient: WikipediaClient,
    private val trailerClient: TrailerClient,
    private val metadataAggregator: MetadataAggregator,
    @ApplicationContext private val context: Context
) : MetadataRepository {

    override suspend fun getMetadata(mediaItem: MediaItem): MediaMetadata? {
        return withContext(Dispatchers.IO) {
            val cached = mediaMetadataDao.findByMediaItemId(mediaItem.id)
            if (cached != null) {
                cached
            } else {
                val fresh = metadataAggregator.aggregate(mediaItem)
                mediaMetadataDao.upsert(fresh)
                fresh
            }
        }
    }

    override suspend fun refreshMetadata(mediaItem: MediaItem): MediaMetadata? {
        return withContext(Dispatchers.IO) {
            val fresh = metadataAggregator.aggregate(mediaItem)
            mediaMetadataDao.upsert(fresh)
            fresh
        }
    }

    override suspend fun searchMetadata(
        query: String,
        category: MediaCategory?,
        limit: Int
    ): List<SearchResult> {
        return withContext(Dispatchers.Default) {
            val items = mutableListOf<SearchResultItem>()

            when (category) {
                null -> {
                    tmdbClient.searchMovies(query, limit / 3).forEach { movie ->
                        items.add(
                            SearchResultItem(
                                id = movie.id,
                                title = movie.title,
                                category = MediaCategory.MOVIES,
                                year = movie.year,
                                rating = movie.rating,
                                posterUrl = movie.posterUrl,
                                backdropUrl = movie.backdropUrl,
                                overview = movie.overview
                            )
                        )
                    }
                    tvmazeClient.searchSeries(query, limit / 3).forEach { series ->
                        items.add(
                            SearchResultItem(
                                id = series.id.toString(),
                                title = series.name,
                                category = MediaCategory.SERIES,
                                year = series.year,
                                rating = series.rating,
                                posterUrl = series.posterUrl,
                                backdropUrl = series.backdropUrl,
                                overview = series.overview
                            )
                        )
                    }
                    itunesClient.searchMusic(query, limit / 3).forEach { music ->
                        items.add(
                            SearchResultItem(
                                id = music.id.toString(),
                                title = music.trackName,
                                category = MediaCategory.MUSIC,
                                year = music.releaseYear,
                                rating = music.rating,
                                posterUrl = music.artworkUrl,
                                backdropUrl = null,
                                overview = music.artistName
                            )
                        )
                    }
                }
                MediaCategory.MOVIES -> {
                    tmdbClient.searchMovies(query, limit).forEach { movie ->
                        items.add(
                            SearchResultItem(
                                id = movie.id,
                                title = movie.title,
                                category = MediaCategory.MOVIES,
                                year = movie.year,
                                rating = movie.rating,
                                posterUrl = movie.posterUrl,
                                backdropUrl = movie.backdropUrl,
                                overview = movie.overview
                            )
                        )
                    }
                }
                MediaCategory.SERIES -> {
                    tvmazeClient.searchSeries(query, limit).forEach { series ->
                        items.add(
                            SearchResultItem(
                                id = series.id.toString(),
                                title = series.name,
                                category = MediaCategory.SERIES,
                                year = series.year,
                                rating = series.rating,
                                posterUrl = series.posterUrl,
                                backdropUrl = series.backdropUrl,
                                overview = series.overview
                            )
                        )
                    }
                }
                MediaCategory.MUSIC -> {
                    itunesClient.searchMusic(query, limit).forEach { music ->
                        items.add(
                            SearchResultItem(
                                id = music.id.toString(),
                                title = music.trackName,
                                category = MediaCategory.MUSIC,
                                year = music.releaseYear,
                                rating = music.rating,
                                posterUrl = music.artworkUrl,
                                backdropUrl = null,
                                overview = music.artistName
                            )
                        )
                    }
                }
                else -> {
                    tmdbClient.searchMovies(query, limit / 2).forEach { movie ->
                        items.add(
                            SearchResultItem(
                                id = movie.id,
                                title = movie.title,
                                category = MediaCategory.MOVIES,
                                year = movie.year,
                                rating = movie.rating,
                                posterUrl = movie.posterUrl,
                                backdropUrl = movie.backdropUrl,
                                overview = movie.overview
                            )
                        )
                    }
                    itunesClient.searchMusic(query, limit / 2).forEach { music ->
                        items.add(
                            SearchResultItem(
                                id = music.id.toString(),
                                title = music.trackName,
                                category = MediaCategory.MUSIC,
                                year = music.releaseYear,
                                rating = music.rating,
                                posterUrl = music.artworkUrl,
                                backdropUrl = null,
                                overview = music.artistName
                            )
                        )
                    }
                }
            }

            val distinct = items.distinctBy { it.title.lowercase() }.take(limit)
            listOf(
                SearchResult(
                    query = query,
                    totalCount = distinct.size,
                    results = distinct,
                    categories = category?.let { listOf(it) } ?: emptyList()
                )
            )
        }
    }

    override suspend fun getTrailer(mediaItem: MediaItem): Trailer? {
        return withContext(Dispatchers.Default) {
            trailerClient.getTrailer(mediaItem)
        }
    }

    override suspend fun getGenres(category: MediaCategory): List<Genre> {
        return withContext(Dispatchers.Default) {
            when (category) {
                MediaCategory.MOVIES, MediaCategory.SERIES -> tmdbClient.getGenres()
                MediaCategory.MUSIC -> itunesClient.getGenres()
                else -> emptyList()
            }
        }
    }

    override fun observeMetadata(mediaItem: MediaItem): Flow<MediaMetadata?> {
        return mediaMetadataDao.findByMediaItemIdFlow(mediaItem.id)
    }

    override suspend fun cacheMetadata(metadata: MediaMetadata) {
        withContext(Dispatchers.IO) {
            mediaMetadataDao.upsert(metadata)
        }
    }

    override suspend fun evictMetadata(mediaItemId: String) {
        withContext(Dispatchers.IO) {
            mediaMetadataDao.deleteByMediaItemId(mediaItemId)
        }
    }
}
