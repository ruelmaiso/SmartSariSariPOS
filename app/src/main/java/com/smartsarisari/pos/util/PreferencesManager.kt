package com.smartsarisari.pos.util

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class PreferencesManager(private val context: Context) {

    companion object {
        private val STORE_NAME = stringPreferencesKey("store_name")
        private val OWNER_NAME = stringPreferencesKey("owner_name")
        private val CONTACT_NUMBER = stringPreferencesKey("contact_number")
        private val STORE_ADDRESS = stringPreferencesKey("store_address")
        private val RECEIPT_HEADER = stringPreferencesKey("receipt_header")
        private val RECEIPT_FOOTER = stringPreferencesKey("receipt_footer")
        private val LOW_STOCK_THRESHOLD = intPreferencesKey("low_stock_threshold")
        private val AUTO_PRINT_RECEIPT = booleanPreferencesKey("auto_print_receipt")
        private val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        private val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        private val INTRO_SEEN = booleanPreferencesKey("intro_seen")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            storeName = prefs[STORE_NAME] ?: "Smart Sari-Sari Store",
            ownerName = prefs[OWNER_NAME] ?: "",
            contactNumber = prefs[CONTACT_NUMBER] ?: "",
            storeAddress = prefs[STORE_ADDRESS] ?: "",
            receiptHeader = prefs[RECEIPT_HEADER] ?: "",
            receiptFooter = prefs[RECEIPT_FOOTER] ?: "Thank you! Come again!",
            lowStockThreshold = prefs[LOW_STOCK_THRESHOLD] ?: 5,
            autoPrintReceipt = prefs[AUTO_PRINT_RECEIPT] ?: false,
            soundEnabled = prefs[SOUND_ENABLED] ?: true,
            notificationsEnabled = prefs[NOTIFICATIONS_ENABLED] ?: true
        )
    }

    val introSeenFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[INTRO_SEEN] ?: false
    }

    suspend fun updateStoreName(value: String) = context.dataStore.edit { it[STORE_NAME] = value }
    suspend fun updateOwnerName(value: String) = context.dataStore.edit { it[OWNER_NAME] = value }
    suspend fun updateContactNumber(value: String) = context.dataStore.edit { it[CONTACT_NUMBER] = value }
    suspend fun updateStoreAddress(value: String) = context.dataStore.edit { it[STORE_ADDRESS] = value }
    suspend fun updateReceiptHeader(value: String) = context.dataStore.edit { it[RECEIPT_HEADER] = value }
    suspend fun updateReceiptFooter(value: String) = context.dataStore.edit { it[RECEIPT_FOOTER] = value }
    suspend fun updateLowStockThreshold(value: Int) = context.dataStore.edit { it[LOW_STOCK_THRESHOLD] = value }
    suspend fun updateAutoPrintReceipt(value: Boolean) = context.dataStore.edit { it[AUTO_PRINT_RECEIPT] = value }
    suspend fun updateSoundEnabled(value: Boolean) = context.dataStore.edit { it[SOUND_ENABLED] = value }
    suspend fun updateNotificationsEnabled(value: Boolean) = context.dataStore.edit { it[NOTIFICATIONS_ENABLED] = value }
    suspend fun setIntroSeen() = context.dataStore.edit { it[INTRO_SEEN] = true }
}

data class AppSettings(
    val storeName: String = "Smart Sari-Sari Store",
    val ownerName: String = "",
    val contactNumber: String = "",
    val storeAddress: String = "",
    val receiptHeader: String = "",
    val receiptFooter: String = "Thank you! Come again!",
    val lowStockThreshold: Int = 5,
    val autoPrintReceipt: Boolean = false,
    val soundEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true
)
