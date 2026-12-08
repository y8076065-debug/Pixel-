package com.example.di

import com.example.timer.SystemTimeProvider
import com.example.timer.TimeProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TimerModule {
  @Binds
  @Singleton
  abstract fun bindTimeProvider(impl: SystemTimeProvider): TimeProvider
}
