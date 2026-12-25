package com.example.cafepos.di

import android.content.Context
import androidx.room.Room
import com.example.cafepos.data.local.dao.OrderDao
import com.example.cafepos.data.local.dao.ProductDao
import com.example.cafepos.data.local.database.CafeDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): CafeDatabase {
        return Room.databaseBuilder(
            context,
            CafeDatabase::class.java,
            "cafe_database"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideOrderDao(
        database: CafeDatabase
    ): OrderDao {
        return database.orderDao()
    }

    @Provides
    fun provideProductDao(
        database: CafeDatabase
    ): ProductDao {
        return database.productDao()
    }
}
