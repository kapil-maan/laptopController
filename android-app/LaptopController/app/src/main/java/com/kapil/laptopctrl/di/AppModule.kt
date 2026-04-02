// di/AppModule.kt
package com.kapil.laptopctrl.di

import android.content.Context
import com.kapil.laptopctrl.data.LaptopRepository
import com.kapil.laptopctrl.data.SettingsRepository
import com.kapil.laptopctrl.network.MouseWebSocketManager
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
    fun provideLaptopRepository(): LaptopRepository = LaptopRepository()

    @Provides
    @Singleton
    fun provideSettingsRepository(
        @ApplicationContext context: Context
    ): SettingsRepository = SettingsRepository(context)

    @Provides
    @Singleton
    fun provideMouseWebSocketManager(): MouseWebSocketManager = MouseWebSocketManager()
}