package io.github.vossiversuchtsmal.bkmrks.di

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import io.github.vossiversuchtsmal.bkmrks.data.local.BookmarkDao
import io.github.vossiversuchtsmal.bkmrks.data.local.BookmarksDatabase
import io.github.vossiversuchtsmal.bkmrks.data.local.FolderDao
import io.github.vossiversuchtsmal.bkmrks.network.CertificateTrust
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

// Qualifier so Hilt knows which DataStore to inject where
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AuthDataStore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SettingsDataStore

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton @AuthDataStore
    fun provideAuthDataStore(@ApplicationContext ctx: Context) =
        PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
            produceFile = { ctx.preferencesDataStoreFile("auth") }
        )

    @Provides @Singleton @SettingsDataStore
    fun provideSettingsDataStore(@ApplicationContext ctx: Context) =
        PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
            produceFile = { ctx.preferencesDataStoreFile("settings") }
        )

    @Provides @Singleton
    fun provideOkHttpClient(certificateTrust: CertificateTrust): OkHttpClient =
        // Certificates and host names are verified by the platform. CAs the user installed
        // on the device are trusted too, see res/xml/network_security_config.xml. The one
        // exception is a server certificate the user has confirmed, see CertificateTrust.
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", "Bkmrks/1.0 (Android) Nextcloud-Bookmarks")
                        .build()
                )
            }
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .addInterceptor(certificateTrust.interceptor)
            .build()

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): BookmarksDatabase =
        Room.databaseBuilder(ctx, BookmarksDatabase::class.java, "bookmarks.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideBookmarkDao(db: BookmarksDatabase): BookmarkDao = db.bookmarkDao()
    @Provides fun provideFolderDao(db: BookmarksDatabase): FolderDao     = db.folderDao()
}
