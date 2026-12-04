package cl.duoc.syncpass.di

import android.content.Context
import androidx.room.Room
import cl.duoc.syncpass.BuildConfig
import cl.duoc.syncpass.data.local.CatalogoDao
import cl.duoc.syncpass.data.local.RegistroDao
import cl.duoc.syncpass.data.local.SyncPassDatabase
import cl.duoc.syncpass.data.local.UsuarioDao
import cl.duoc.syncpass.data.remote.AuthApi
import cl.duoc.syncpass.data.remote.CatalogoApi
import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.data.remote.SyncApi
import cl.duoc.syncpass.data.remote.TokenInterceptor
import cl.duoc.syncpass.sync.SyncScheduler
import cl.duoc.syncpass.sync.WorkManagerSyncScheduler
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun baseDeDatos(@ApplicationContext context: Context): SyncPassDatabase =
        Room.databaseBuilder(context, SyncPassDatabase::class.java, "syncpass.db")
            .addMigrations(SyncPassDatabase.MIGRACION_1_2)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun usuarioDao(db: SyncPassDatabase): UsuarioDao = db.usuarioDao()

    @Provides
    fun catalogoDao(db: SyncPassDatabase): CatalogoDao = db.catalogoDao()

    @Provides
    fun registroDao(db: SyncPassDatabase): RegistroDao = db.registroDao()

    @Provides
    @Singleton
    fun gson(): Gson = GsonBuilder().setLenient().create()

    @Provides
    @Singleton
    fun clienteHttp(sesionStore: SesionStore): OkHttpClient {
        val registro = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .addInterceptor(TokenInterceptor(sesionStore))
            .addInterceptor(registro)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun retrofit(cliente: OkHttpClient, gson: Gson): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()

    @Provides
    @Singleton
    fun authApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun syncApi(retrofit: Retrofit): SyncApi = retrofit.create(SyncApi::class.java)

    @Provides
    @Singleton
    fun catalogoApi(retrofit: Retrofit): CatalogoApi = retrofit.create(CatalogoApi::class.java)

    @Provides
    @Singleton
    fun syncScheduler(@ApplicationContext context: Context): SyncScheduler =
        WorkManagerSyncScheduler(context)
}
