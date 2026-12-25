package com.example.cafepos.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.cafepos.data.local.entity.OrderEntity
import com.example.cafepos.data.local.entity.OrderLineEntity
import com.example.cafepos.data.local.entity.OrderWithDetails
import com.example.cafepos.data.local.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {

    @Transaction
    @Query("SELECT * FROM orders ORDER BY createdAtServerTime ASC")
    fun getAllOrdersWithDetails(): Flow<List<OrderWithDetails>>

    @Transaction
    @Query("SELECT * FROM orders WHERE serverDateStr = :dateStr ORDER BY createdAtServerTime ASC")
    fun getOrdersForDate(dateStr: String): Flow<List<OrderWithDetails>>

    @Transaction
    @Query("SELECT * FROM orders WHERE status = 'PAID_UNSYNCED' OR status = 'FAILED' ORDER BY createdAtServerTime ASC")
    suspend fun getUnsyncedOrders(): List<OrderWithDetails>

    @Transaction
    @Query("SELECT * FROM orders WHERE status != 'SYNCED'")
    fun getUnsyncedOrdersFlow(): Flow<List<OrderWithDetails>>

    @Query("SELECT COUNT(*) FROM orders WHERE serverDateStr = :dateStr")
    suspend fun getCountForDate(dateStr: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLines(lines: List<OrderLineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentEntity>)

    @Transaction
    suspend fun insertCompleteOrder(
        order: OrderEntity,
        lines: List<OrderLineEntity>,
        payments: List<PaymentEntity>
    ) {
        insertOrder(order)
        insertLines(lines)
        insertPayments(payments)
    }

    @Query("UPDATE orders SET status = :status, serverOrderNo = :serverOrderNo, syncAttempts = :syncAttempts WHERE orderId = :orderId")
    suspend fun updateOrderStatus(
        orderId: String,
        status: String,
        serverOrderNo: String?,
        syncAttempts: Int
    )

    @Query("UPDATE orders SET syncAttempts = :syncAttempts, status = :status WHERE orderId = :orderId")
    suspend fun updateSyncAttempts(
        orderId: String,
        syncAttempts: Int,
        status: String
    )
}
