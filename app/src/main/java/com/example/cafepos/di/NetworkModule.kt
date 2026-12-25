package com.example.cafepos.di


import com.example.cafepos.data.remote.FakeApiServiceImpl
import com.example.cafepos.data.remote.interFace.FakeApiService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkModule {

    @Binds
    @Singleton
    abstract fun bindFakeApiService(
        impl: FakeApiServiceImpl
    ): FakeApiService
}
