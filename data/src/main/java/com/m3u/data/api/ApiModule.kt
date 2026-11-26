@file:Suppress("unused")

package com.m3u.data.api

import android.content.Context
import com.chuckerteam.chucker.api.ChuckerInterceptor
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class OkhttpClient(val chucker: Boolean)

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class ProviderOkhttpClient

/** Skips certificate checks. Only for playlists that opted in with "allow invalid certificates". */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class InsecureOkhttpClient

@Module
@InstallIn(SingletonComponent::class)
internal object ApiModule {
    @Provides
    @Singleton
    @OkhttpClient(true)
    fun provideChuckerOkhttpClient(
        @ApplicationContext context: Context,
        @OkhttpClient(false) okhttpClient: OkHttpClient
    ): OkHttpClient {
        return okhttpClient
            .newBuilder()
            .addInterceptor(
                ChuckerInterceptor.Builder(context)
                    .maxContentLength(10240)
                    .build()
            )
            .build()
    }

    @Provides
    @Singleton
    @OkhttpClient(false)
    fun provideOkhttpClient(
        insecureTlsHosts: InsecureTlsHosts,
        @InsecureOkhttpClient insecureClient: OkHttpClient,
    ): OkHttpClient {
        return baseOkhttpClientBuilder()
            .addInterceptor(::catchingInterceptor)
            .addInterceptor(InsecureTlsRouting(insecureTlsHosts, insecureClient))
            .build()
    }

    @Provides
    @Singleton
    @InsecureOkhttpClient
    fun provideInsecureOkhttpClient(): OkHttpClient = baseOkhttpClientBuilder()
        .addInterceptor(::catchingInterceptor)
        .trustAllCertificates()
        .build()

    private fun baseOkhttpClientBuilder(): OkHttpClient.Builder = OkHttpClient.Builder()
        .authenticator(Authenticator.JAVA_NET_AUTHENTICATOR)

    // Network errors become a 999 response instead of an exception; callers rely on it.
    private fun catchingInterceptor(chain: okhttp3.Interceptor.Chain): Response {
        val request = chain.request()
        return try {
            chain.proceed(request)
        } catch (e: Exception) {
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(999)
                .message(e.message.orEmpty())
                .body("{${e}}".toResponseBody())
                .build()
        }
    }


    @Provides
    @Singleton
    @ProviderOkhttpClient
    fun provideProviderOkhttpClient(): OkHttpClient = OkHttpClient.Builder().build()

    @Provides
    @Singleton
    fun provideRetrofitBuilder(
        @OkhttpClient(true) okHttpClient: OkHttpClient
    ): Retrofit.Builder {
        val json = Json {
            ignoreUnknownKeys = true
            prettyPrint = false
        }
        val mediaType = "application/json".toMediaType()
        return Retrofit.Builder()
            .addConverterFactory(json.asConverterFactory(mediaType))
            .client(okHttpClient)
    }
}
