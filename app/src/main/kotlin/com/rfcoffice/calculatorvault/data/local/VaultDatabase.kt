package com.rfcoffice.calculatorvault.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.migration.Migration
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rfcoffice.calculatorvault.data.local.dao.BackupHistoryDao
import com.rfcoffice.calculatorvault.data.local.dao.CallLogDao
import com.rfcoffice.calculatorvault.data.local.dao.SavedRecordDao
import com.rfcoffice.calculatorvault.data.local.dao.SmsDao
import com.rfcoffice.calculatorvault.data.local.entity.BackupHistoryEntity
import com.rfcoffice.calculatorvault.data.local.entity.BackupSourceType
import com.rfcoffice.calculatorvault.data.local.entity.BackupStatus
import com.rfcoffice.calculatorvault.data.local.entity.CallDirection
import com.rfcoffice.calculatorvault.data.local.entity.CallLogBackupEntity
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordCategory
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordEntity
import com.rfcoffice.calculatorvault.data.local.entity.SmsBackupEntity
import com.rfcoffice.calculatorvault.data.local.entity.SmsDirection
import com.rfcoffice.calculatorvault.security.KeystoreManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

class VaultConverters {
    @TypeConverter fun fromSmsDirection(v: SmsDirection): String = v.name
    @TypeConverter fun toSmsDirection(v: String): SmsDirection = SmsDirection.valueOf(v)

    @TypeConverter fun fromCallDirection(v: CallDirection): String = v.name
    @TypeConverter fun toCallDirection(v: String): CallDirection = CallDirection.valueOf(v)

    @TypeConverter fun fromSavedCategory(v: SavedRecordCategory): String = v.name
    @TypeConverter fun toSavedCategory(v: String): SavedRecordCategory = SavedRecordCategory.valueOf(v)

    @TypeConverter fun fromBackupSourceType(v: BackupSourceType): String = v.name
    @TypeConverter fun toBackupSourceType(v: String): BackupSourceType = BackupSourceType.valueOf(v)

    @TypeConverter fun fromBackupStatus(v: BackupStatus): String = v.name
    @TypeConverter fun toBackupStatus(v: String): BackupStatus = BackupStatus.valueOf(v)
}

@Database(
    entities = [
        SmsBackupEntity::class,
        CallLogBackupEntity::class,
        SavedRecordEntity::class,
        BackupHistoryEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(VaultConverters::class)
abstract class VaultDatabase : RoomDatabase() {

    abstract fun smsDao(): SmsDao
    abstract fun callLogDao(): CallLogDao
    abstract fun savedRecordDao(): SavedRecordDao
    abstract fun backupHistoryDao(): BackupHistoryDao

    companion object {
        private const val DB_NAME = "rfc_vault_encrypted.db"

        @Volatile
        private var instance: VaultDatabase? = null

        fun getInstance(context: Context, keystoreManager: KeystoreManager): VaultDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext, keystoreManager).also {
                    instance = it
                }
            }
        }

        private fun buildDatabase(
            context: Context,
            keystoreManager: KeystoreManager
        ): VaultDatabase {
            System.loadLibrary("sqlcipher")
            val passphrase = keystoreManager.getOrCreateDatabasePassphrase()
            val factory = SupportOpenHelperFactory(passphrase)
            return Room.databaseBuilder(
                context,
                VaultDatabase::class.java,
                DB_NAME
            )
                .openHelperFactory(factory)
                .addMigrations(MIGRATION_1_2)
                .build()
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `backup_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `smsCount` INTEGER NOT NULL,
                        `callCount` INTEGER NOT NULL,
                        `savedCount` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `destinationLabel` TEXT NOT NULL,
                        `errorMessage` TEXT
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
