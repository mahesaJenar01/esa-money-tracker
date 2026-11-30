package com.esa.moneytracker.notifications

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import java.util.UUID

@Entity(tableName = "notification_sources")
data class NotificationSource(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val bankId: String,
)

@Entity(tableName = "transaction_alerts", indices = [Index("fingerprint", "postedAt")])
data class TransactionAlert(
    @PrimaryKey val id: String,
    val fingerprint: String,
    val appLabel: String,
    val bankId: String,
    val bankName: String,
    val typeId: String?,
    val amount: Long,
    val title: String,
    val body: String,
    val postedAt: Long,
    val checked: Boolean = false,
) {
    fun recordId(): String = UUID.nameUUIDFromBytes("transaction-alert:$id".toByteArray()).toString()
}

@Dao
interface NotificationTrackerDao {
    @Query("SELECT * FROM notification_sources ORDER BY appLabel COLLATE NOCASE, packageName")
    fun observeSources(): Flow<List<NotificationSource>>

    @Query("SELECT * FROM notification_sources WHERE packageName = :packageName")
    suspend fun findSource(packageName: String): NotificationSource?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSource(source: NotificationSource)

    @Query("DELETE FROM notification_sources WHERE packageName = :packageName")
    suspend fun removeSource(packageName: String)

    @Query("SELECT * FROM transaction_alerts WHERE checked = :checked ORDER BY postedAt DESC, id DESC")
    fun observeAlerts(checked: Boolean): Flow<List<TransactionAlert>>

    @Query("SELECT COUNT(*) FROM transaction_alerts WHERE checked = 0")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM transaction_alerts WHERE id = :id")
    suspend fun findAlert(id: String): TransactionAlert?

    @Query("UPDATE transaction_alerts SET checked = :checked WHERE id = :id")
    suspend fun setChecked(id: String, checked: Boolean)

    @Query("SELECT EXISTS(SELECT 1 FROM transaction_alerts WHERE fingerprint = :fingerprint AND postedAt BETWEEN :from AND :until)")
    suspend fun hasRecentAlert(fingerprint: String, from: Long, until: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlert(alert: TransactionAlert): Long
}

// Notification snippets and source choices stay on this device. The main
// ledger database is the only database included in Android's backup rules.
@Database(entities = [NotificationSource::class, TransactionAlert::class], version = 1)
abstract class NotificationTrackerDatabase : RoomDatabase() {
    abstract fun trackerDao(): NotificationTrackerDao
}

class NotificationTracker(context: Context) {
    private val database = Room.databaseBuilder(
        context.applicationContext,
        NotificationTrackerDatabase::class.java,
        "notification_tracker.db",
    ).build()
    val dao = database.trackerDao()

    suspend fun capture(
        source: NotificationSource,
        bankName: String,
        notificationKey: String,
        postedAt: Long,
        title: String,
        body: String,
        detection: DetectedTransaction,
    ): Boolean {
        val fingerprint = digest("$notificationKey\n$title\n$body")
        val alert = TransactionAlert(
            id = digest("$fingerprint\n$postedAt"),
            fingerprint = fingerprint,
            appLabel = source.appLabel,
            bankId = source.bankId,
            bankName = bankName,
            typeId = detection.type?.id,
            amount = detection.amount,
            title = title,
            body = body,
            postedAt = postedAt,
        )
        return database.withTransaction {
            // Android can repost the same content while updating a notification.
            val repeatWindow = 10_000L
            dao.findSource(source.packageName) == source &&
                !dao.hasRecentAlert(fingerprint, postedAt - repeatWindow, postedAt + repeatWindow) &&
                dao.insertAlert(alert) != -1L
        }
    }

    private fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray())
        .joinToString("") { "%02x".format(it) }
}
