package com.leadmap.app.di

import android.content.Context
import androidx.room.Room
import com.leadmap.app.data.local.CachedPlaceDao
import com.leadmap.app.data.local.LeadMapDatabase
import com.leadmap.app.data.local.SavedLeadDao
import com.leadmap.app.data.repository.LeadRepositoryImpl
import com.leadmap.app.data.repository.PlaceSearchRepositoryImpl
import com.leadmap.app.data.repository.ProviderSettingsRepositoryImpl
import com.leadmap.app.domain.repository.LeadRepository
import com.leadmap.app.domain.repository.PlaceSearchRepository
import com.leadmap.app.domain.repository.ProviderSettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkAndDatabaseModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LeadMapDatabase =
        Room.databaseBuilder(
            context,
            LeadMapDatabase::class.java,
            LeadMapDatabase.DATABASE_NAME
        ).fallbackToDestructiveMigration().build()

    @Provides
    fun provideSavedLeadDao(db: LeadMapDatabase): SavedLeadDao = db.savedLeadDao()

    @Provides
    fun provideCachedPlaceDao(db: LeadMapDatabase): CachedPlaceDao = db.cachedPlaceDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindLeadRepository(impl: LeadRepositoryImpl): LeadRepository

    @Binds
    @Singleton
    abstract fun bindPlaceSearchRepository(impl: PlaceSearchRepositoryImpl): PlaceSearchRepository

    @Binds
    @Singleton
    abstract fun bindProviderSettingsRepository(impl: ProviderSettingsRepositoryImpl): ProviderSettingsRepository
}
