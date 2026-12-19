package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.*

@Database(
    entities = [
        UserEntity::class,
        GuestSessionEntity::class,
        VerificationSessionEntity::class,
        DocumentEntity::class,
        VerificationSignalEntity::class,
        AuditEventEntity::class,
        CleanupJobEntity::class,
        VaultDocumentEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun guestSessionDao(): GuestSessionDao
    abstract fun verificationDao(): VerificationDao
    abstract fun documentDao(): DocumentDao
    abstract fun verificationSignalDao(): VerificationSignalDao
    abstract fun auditDao(): AuditDao
    abstract fun cleanupDao(): CleanupDao
    abstract fun vaultDao(): VaultDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "trustverify_secure.db"
                ).fallbackToDestructiveMigration(true)
                 .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
