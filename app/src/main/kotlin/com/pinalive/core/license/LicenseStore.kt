package com.pinalive.core.license

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.licenseDataStore by preferencesDataStore(name = "license")

/**
 * Pro durumu + lisans anahtarı (DataStore). Freemium: Pro değilken 2 app sınırı.
 */
class LicenseStore(private val context: Context) {

    val isPro: Flow<Boolean> = context.licenseDataStore.data.map { it[KEY_IS_PRO] ?: false }

    suspend fun setPro(key: String, tier: String) {
        context.licenseDataStore.edit {
            it[KEY_IS_PRO] = true
            it[KEY_LICENSE_KEY] = key
            it[KEY_TIER] = tier
        }
    }

    suspend fun clear() {
        context.licenseDataStore.edit {
            it[KEY_IS_PRO] = false
            it.remove(KEY_LICENSE_KEY)
        }
    }

    companion object {
        /** Ücretsiz katmanda korunabilecek app sayısı. */
        const val FREE_APP_LIMIT = 2

        private val KEY_IS_PRO = booleanPreferencesKey("is_pro")
        private val KEY_LICENSE_KEY = stringPreferencesKey("license_key")
        private val KEY_TIER = stringPreferencesKey("tier")
    }
}
