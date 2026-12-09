package com.jewale.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jewale.core.model.LocationShareSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "jewale_settings")

class LocationRepository(private val context: Context) {

    // Real active sharing sessions, starts empty (no mock data)
    private val _sharingSessions = MutableStateFlow<List<LocationShareSession>>(emptyList())
    val sharingSessions = _sharingSessions.asStateFlow()

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun getDeviceLocation(): Location? {
        if (!hasLocationPermission()) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        return try {
            val gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            gps ?: net
        } catch (_: Exception) {
            null
        }
    }

    fun startSharing(contactName: String, durationHours: Int): LocationShareSession? {
        val loc = getDeviceLocation() ?: return null
        val session = LocationShareSession(
            sessionId = UUID.randomUUID().toString(),
            sharerName = contactName,
            latitude = loc.latitude,
            longitude = loc.longitude,
            accuracyMeters = loc.accuracy,
            lastUpdated = System.currentTimeMillis(),
            expiresAt = System.currentTimeMillis() + durationHours * 3600 * 1000L,
            isActive = true
        )
        _sharingSessions.value = _sharingSessions.value + session
        return session
    }

    fun stopSharing(sessionId: String) {
        _sharingSessions.value = _sharingSessions.value.filter { it.sessionId != sessionId }
    }
}

class SettingsRepository(private val context: Context) {

    companion object {
        val KEY_VPN_MONITORING = booleanPreferencesKey("vpn_monitoring")
        val KEY_THREAT_INTEL = booleanPreferencesKey("threat_intel")
        val KEY_CALL_PROTECTION = booleanPreferencesKey("call_protection")
        val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
        val KEY_LANGUAGE = stringPreferencesKey("language")
    }

    val vpnMonitoringFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_VPN_MONITORING] ?: true }
    val threatIntelFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_THREAT_INTEL] ?: true }
    val callProtectionFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_CALL_PROTECTION] ?: true }
    val darkThemeFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_DARK_THEME] ?: true }
    val languageFlow: Flow<String> = context.dataStore.data.map { it[KEY_LANGUAGE] ?: "English" }

    suspend fun setVpnMonitoring(enabled: Boolean) {
        context.dataStore.edit { it[KEY_VPN_MONITORING] = enabled }
    }

    suspend fun setThreatIntel(enabled: Boolean) {
        context.dataStore.edit { it[KEY_THREAT_INTEL] = enabled }
    }

    suspend fun setCallProtection(enabled: Boolean) {
        context.dataStore.edit { it[KEY_CALL_PROTECTION] = enabled }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DARK_THEME] = enabled }
    }

    suspend fun setLanguage(lang: String) {
        context.dataStore.edit { it[KEY_LANGUAGE] = lang }
    }
}
