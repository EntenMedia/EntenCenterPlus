package de.entencenter.core.di

import android.content.Context
import androidx.room.Migration
import androidx.room.Room
import androidx.room.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.entencenter.core.data.local.dao.NasCredentialDao
import de.entencenter.core.data.local.dao.UserProfileDao
import de.entencenter.core.data.local.database.SecurityDatabase
import de.entencenter.core.data.repository.AuthRepository
import de.entencenter.core.data.repository.UserProfileRepository
import de.entencenter.core.security.CryptoUtils
import de.entencenter.core.security.EncryptedPreferencesDelegate
import de.entencenter.core.security.KeystoreHelper
import de.entencenter.core.security.PasswordHasher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS user_profiles (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    fsk_rating INTEGER NOT NULL DEFAULT 0,
                    created_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS nas_credentials (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    nas_name TEXT NOT NULL,
                    host TEXT NOT NULL,
                    port INTEGER NOT NULL DEFAULT 0,
                    username TEXT NOT NULL,
                    encrypted_password TEXT NOT NULL,
                    protocol TEXT NOT NULL,
                    created_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    @Provides
    @Singleton
    fun provideKeystoreHelper(@ApplicationContext context: Context): KeystoreHelper =
        KeystoreHelper(context)

    @Provides
    @Singleton
    fun provideCryptoUtils(keystoreHelper: KeystoreHelper): CryptoUtils =
        CryptoUtils(keystoreHelper)

    @Provides
    @Singleton
    fun providePasswordHasher(): PasswordHasher = PasswordHasher()

    @Provides
    @Singleton
    fun provideEncryptedPreferencesDelegate(
        @ApplicationContext context: Context,
        cryptoUtils: CryptoUtils
    ): EncryptedPreferencesDelegate =
        EncryptedPreferencesDelegate(context, cryptoUtils)

    @Provides
    @Singleton
    fun provideSecurityDatabase(@ApplicationContext context: Context): SecurityDatabase =
        Room.databaseBuilder(
            context.applicationContext,
            SecurityDatabase::class.java,
            "entencenter_security.db"
        )
        .addMigrations(MIGRATION_1_2)
        .exportSchema(true)
        .build()

    @Provides
    @Singleton
    fun provideUserProfileDao(database: SecurityDatabase): UserProfileDao =
        database.userProfileDao()

    @Provides
    @Singleton
    fun provideNasCredentialDao(database: SecurityDatabase): NasCredentialDao =
        database.nasCredentialDao()

    @Provides
    @Singleton
    fun provideAuthRepository(
        userProfileDao: UserProfileDao,
        nasCredentialDao: NasCredentialDao,
        passwordHasher: PasswordHasher,
        cryptoUtils: CryptoUtils,
        encryptedPreferencesDelegate: EncryptedPreferencesDelegate
    ): AuthRepository =
        AuthRepository(
            userProfileDao = userProfileDao,
            nasCredentialDao = nasCredentialDao,
            passwordHasher = passwordHasher,
            cryptoUtils = cryptoUtils,
            encryptedPreferencesDelegate = encryptedPreferencesDelegate
        )

    @Provides
    @Singleton
    fun provideUserProfileRepository(
        userProfileDao: UserProfileDao,
        encryptedPreferencesDelegate: EncryptedPreferencesDelegate,
        cryptoUtils: CryptoUtils
    ): UserProfileRepository =
        UserProfileRepository(userProfileDao, encryptedPreferencesDelegate, cryptoUtils)
}
