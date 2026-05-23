package com.omni.llmdashboard.di

import android.content.Context
import com.omni.llmdashboard.data.local.OmniCookieManager
import com.omni.llmdashboard.data.local.SecureSessionStorage
import com.omni.llmdashboard.data.repository.SessionRepository
import com.omni.llmdashboard.engine.HeadlessWebViewPool
import com.omni.llmdashboard.engine.JsBridgeHandler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSecureSessionStorage(
        @ApplicationContext context: Context
    ): SecureSessionStorage = SecureSessionStorage(context)

    @Provides
    @Singleton
    fun provideOmniCookieManager(
        secureStorage: SecureSessionStorage
    ): OmniCookieManager = OmniCookieManager(secureStorage)

    @Provides
    @Singleton
    fun provideSessionRepository(
        secureStorage: SecureSessionStorage,
        cookieManager: OmniCookieManager
    ): SessionRepository = SessionRepository(secureStorage, cookieManager)

    @Provides
    @Singleton
    fun provideJsBridgeHandler(): JsBridgeHandler = JsBridgeHandler()

    @Provides
    @Singleton
    fun provideHeadlessWebViewPool(
        @ApplicationContext context: Context,
        bridgeHandler: JsBridgeHandler,
        cookieManager: OmniCookieManager
    ): HeadlessWebViewPool = HeadlessWebViewPool(context, bridgeHandler, cookieManager)
}
