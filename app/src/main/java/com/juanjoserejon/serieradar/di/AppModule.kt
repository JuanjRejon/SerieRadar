package com.juanjoserejon.serieradar.di

import android.content.Context
import androidx.room.Room
import com.juanjoserejon.serieradar.BuildConfig
import com.juanjoserejon.serieradar.data.local.SearchCacheDataSource
import com.juanjoserejon.serieradar.data.local.room.SearchCacheDao
import com.juanjoserejon.serieradar.data.local.room.SearchCacheDataSourceImpl
import com.juanjoserejon.serieradar.data.local.room.SearchCacheDatabase
import com.juanjoserejon.serieradar.data.remote.TvShowDataSource
import com.juanjoserejon.serieradar.data.remote.TvShowDataSourceImpl
import com.juanjoserejon.serieradar.data.remote.TvmazeApi
import com.juanjoserejon.serieradar.data.remote.TvmazeRateLimiter
import com.juanjoserejon.serieradar.data.repository.TvShowRepositoryImpl
import com.juanjoserejon.serieradar.domain.repository.TvShowRepository
import com.juanjoserejon.serieradar.domain.usecase.GetTvShowDetailUseCase
import com.juanjoserejon.serieradar.domain.usecase.GetTvShowDetailUseCaseImpl
import com.juanjoserejon.serieradar.domain.usecase.SearchTvShowsUseCase
import com.juanjoserejon.serieradar.domain.usecase.SearchTvShowsUseCaseImpl
import com.juanjoserejon.serieradar.presentation.detail.DetailViewModel
import com.juanjoserejon.serieradar.presentation.search.SearchViewModel
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.viewModel
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlin.time.Clock
import kotlin.time.TimeSource

private const val TVMAZE_BASE_URL = "https://api.tvmaze.com/"

internal val appModule = module {
    single<Json> { create(::createJson) }
    single<OkHttpClient> { create(::createOkHttpClient) }
    single<TvmazeApi> { create(::createTvmazeApi) }
    single<Clock> { Clock.System }
    single<TimeSource.WithComparableMarks> { TimeSource.Monotonic }

    single<TvmazeRateLimiter> { create(::TvmazeRateLimiter) }
    single<TvShowDataSource> { create(::TvShowDataSourceImpl) }
    single<SearchCacheDatabase> { create(::createSearchCacheDatabase) }
    single<SearchCacheDao> { create(::createSearchCacheDao) }
    single<SearchCacheDataSource> { create(::SearchCacheDataSourceImpl) }
    single<TvShowRepository> { create(::TvShowRepositoryImpl) }

    factory<SearchTvShowsUseCase> { create(::SearchTvShowsUseCaseImpl) }
    factory<GetTvShowDetailUseCase> { create(::GetTvShowDetailUseCaseImpl) }

    viewModel<SearchViewModel>()
    viewModel<DetailViewModel>()
}

private fun createJson(): Json = Json { ignoreUnknownKeys = true }

private fun createOkHttpClient(): OkHttpClient =
    OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "SerieRadar/${BuildConfig.VERSION_NAME}")
                .build()
            chain.proceed(request)
        }
        .build()

private fun createTvmazeApi(
    client: OkHttpClient,
    json: Json,
): TvmazeApi =
    Retrofit.Builder()
        .baseUrl(TVMAZE_BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(TvmazeApi::class.java)

private fun createSearchCacheDatabase(
    context: Context,
): SearchCacheDatabase = Room.inMemoryDatabaseBuilder(context, SearchCacheDatabase::class.java).build()

private fun createSearchCacheDao(
    database: SearchCacheDatabase,
): SearchCacheDao = database.searchCacheDao()
