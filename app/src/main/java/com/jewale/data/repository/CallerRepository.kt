package com.jewale.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.jewale.core.model.CallerInfo
import com.jewale.core.model.CallerStatus
import com.jewale.data.database.CallerEntity
import com.jewale.data.database.JewaleDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class CallerRepository(private val context: Context) {

    private val db = JewaleDatabase.getInstance(context)

    /**
     * Synchronizes real phone call logs from Android system (if permission granted).
     */
    suspend fun syncDeviceCallLogs(): Int = withContext(Dispatchers.IO) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) return@withContext 0

        var count = 0
        try {
            val cursor: Cursor? = context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(
                    CallLog.Calls.NUMBER,
                    CallLog.Calls.CACHED_NAME,
                    CallLog.Calls.DATE,
                    CallLog.Calls.TYPE
                ),
                null,
                null,
                "${CallLog.Calls.DATE} DESC LIMIT 50"
            )

            cursor?.use { c ->
                val numberIdx = c.getColumnIndex(CallLog.Calls.NUMBER)
                val nameIdx = c.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val dateIdx = c.getColumnIndex(CallLog.Calls.DATE)

                while (c.moveToNext()) {
                    val number = if (numberIdx >= 0) c.getString(numberIdx) else null
                    if (number.isNullOrBlank()) continue

                    val cachedName = if (nameIdx >= 0) c.getString(nameIdx) else null
                    val date = if (dateIdx >= 0) c.getLong(dateIdx) else System.currentTimeMillis()

                    val contactName = cachedName ?: resolveContactName(number)
                    val intel = analyzePhoneNumber(number)

                    val entity = CallerEntity(
                        phoneNumber = number,
                        contactName = contactName,
                        country = intel.country,
                        countryCode = intel.countryCode,
                        region = intel.region,
                        carrier = intel.carrier,
                        numberType = intel.numberType,
                        spamScore = intel.spamScore,
                        reportsCount = intel.reportsCount,
                        isSpam = intel.isSpam,
                        status = CallerStatus.UNKNOWN.name,
                        lastTimestamp = date
                    )

                    // Insert if not already in DB
                    val existing = db.callerDao().findByNumber(number)
                    if (existing == null) {
                        db.callerDao().insert(entity)
                        count++
                    }
                }
            }
        } catch (_: Exception) {}

        return@withContext count
    }

    /**
     * Aggregates real device call metrics for today (incoming, outgoing, missed, most-called contact, duration).
     */
    suspend fun getCallMetricSummary(dailyThresholdSec: Long = 3600L): com.jewale.core.model.CallMetricSummary = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
            return@withContext com.jewale.core.model.CallMetricSummary(dailyDurationThresholdSec = dailyThresholdSec)
        }

        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val midnight = cal.timeInMillis

        var totalCalls = 0
        var incCalls = 0
        var outCalls = 0
        var missedCalls = 0
        var incDuration = 0L
        var outDuration = 0L

        val contactCountMap = mutableMapOf<String, Int>()
        val contactDurationMap = mutableMapOf<String, Long>()

        try {
            val cursor = context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(
                    CallLog.Calls.NUMBER,
                    CallLog.Calls.CACHED_NAME,
                    CallLog.Calls.DURATION,
                    CallLog.Calls.TYPE,
                    CallLog.Calls.DATE
                ),
                "${CallLog.Calls.DATE} >= ?",
                arrayOf(midnight.toString()),
                "${CallLog.Calls.DATE} DESC"
            )

            cursor?.use { c ->
                val numIdx = c.getColumnIndex(CallLog.Calls.NUMBER)
                val nameIdx = c.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val durIdx = c.getColumnIndex(CallLog.Calls.DURATION)
                val typeIdx = c.getColumnIndex(CallLog.Calls.TYPE)

                while (c.moveToNext()) {
                    totalCalls++
                    val num = if (numIdx >= 0) c.getString(numIdx) ?: "Unknown" else "Unknown"
                    val name = if (nameIdx >= 0) c.getString(nameIdx) ?: num else num
                    val dur = if (durIdx >= 0) c.getLong(durIdx) else 0L
                    val type = if (typeIdx >= 0) c.getInt(typeIdx) else CallLog.Calls.INCOMING_TYPE

                    when (type) {
                        CallLog.Calls.INCOMING_TYPE -> {
                            incCalls++
                            incDuration += dur
                        }
                        CallLog.Calls.OUTGOING_TYPE -> {
                            outCalls++
                            outDuration += dur
                        }
                        CallLog.Calls.MISSED_TYPE -> missedCalls++
                    }

                    contactCountMap[name] = (contactCountMap[name] ?: 0) + 1
                    contactDurationMap[name] = (contactDurationMap[name] ?: 0L) + dur
                }
            }
        } catch (_: Exception) {}

        val mostCalled = contactCountMap.maxByOrNull { it.value }
        val mostTalked = contactDurationMap.maxByOrNull { it.value }

        com.jewale.core.model.CallMetricSummary(
            totalCalls = totalCalls,
            totalIncomingDurationSec = incDuration,
            totalOutgoingDurationSec = outDuration,
            totalDurationSec = incDuration + outDuration,
            incomingCalls = incCalls,
            outgoingCalls = outCalls,
            missedCalls = missedCalls,
            mostCalledContact = mostCalled?.key,
            mostCalledCount = mostCalled?.value ?: 0,
            mostTalkedContact = mostTalked?.key,
            mostTalkedDurationSec = mostTalked?.value ?: 0L,
            dailyDurationThresholdSec = dailyThresholdSec
        )
    }

    /**
     * Queries all device contacts from ContactsContract.
     */
    suspend fun getDeviceContacts(): List<com.jewale.core.model.ContactItem> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return@withContext emptyList()
        }

        val list = mutableListOf<com.jewale.core.model.ContactItem>()
        val contactMap = mutableMapOf<String, MutableList<String>>() // id -> phoneNumbers
        val contactNames = mutableMapOf<String, String>() // id -> name

        try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )

            cursor?.use { c ->
                val idIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

                while (c.moveToNext()) {
                    val id = if (idIdx >= 0) c.getString(idIdx) ?: continue else continue
                    val name = if (nameIdx >= 0) c.getString(nameIdx) ?: "Unknown" else "Unknown"
                    val number = if (numIdx >= 0) c.getString(numIdx) ?: "" else ""

                    contactNames[id] = name
                    if (number.isNotBlank()) {
                        contactMap.getOrPut(id) { mutableListOf() }.add(number)
                    }
                }
            }

            for ((id, numbers) in contactMap) {
                val name = contactNames[id] ?: "Unknown"
                val normalized = normalizePhoneNumber(numbers.firstOrNull() ?: "")
                list.add(
                    com.jewale.core.model.ContactItem(
                        id = id,
                        name = name,
                        phoneNumbers = numbers,
                        normalizedNumber = normalized,
                        hasMultipleNumbers = numbers.size > 1
                    )
                )
            }
        } catch (_: Exception) {}

        list
    }

    /**
     * Detects candidate duplicate contacts:
     * 1. Exact normalized phone numbers across different contact IDs.
     * 2. Similar / identical display names with multiple entries.
     */
    suspend fun getDuplicateContacts(): List<com.jewale.core.model.DuplicateContactGroup> = withContext(Dispatchers.IO) {
        val contacts = getDeviceContacts()
        val groups = mutableListOf<com.jewale.core.model.DuplicateContactGroup>()

        // 1. Group by exact normalized number
        val byNumber = contacts.filter { it.normalizedNumber.length >= 7 }
            .groupBy { it.normalizedNumber }
            .filter { it.value.size > 1 }

        for ((num, dups) in byNumber) {
            groups.add(
                com.jewale.core.model.DuplicateContactGroup(
                    normalizedKey = num,
                    type = com.jewale.core.model.DuplicateContactType.EXACT_NUMBER,
                    contacts = dups
                )
            )
        }

        // 2. Group by identical display name
        val byName = contacts.filter { it.name.isNotBlank() && it.name != "Unknown" }
            .groupBy { it.name.trim().lowercase() }
            .filter { it.value.size > 1 }

        for ((name, dups) in byName) {
            // Avoid adding if already added via number
            if (groups.none { it.normalizedKey == name }) {
                groups.add(
                    com.jewale.core.model.DuplicateContactGroup(
                        normalizedKey = dups.first().name,
                        type = com.jewale.core.model.DuplicateContactType.SAME_NAME,
                        contacts = dups
                    )
                )
            }
        }

        groups
    }

    /**
     * Normalizes phone numbers for reliable comparison across Ethiopian and international formats.
     */
    fun normalizePhoneNumber(raw: String): String {
        val digitsOnly = raw.replace(Regex("[^0-9+]"), "")
        return when {
            digitsOnly.startsWith("+251") -> digitsOnly
            digitsOnly.startsWith("09") -> "+251" + digitsOnly.substring(1)
            digitsOnly.startsWith("07") -> "+251" + digitsOnly.substring(1)
            digitsOnly.startsWith("011") -> "+251" + digitsOnly.substring(1)
            digitsOnly.startsWith("00") -> "+" + digitsOnly.substring(2)
            else -> digitsOnly
        }
    }

    /**
     * Deletes a contact with user authorization.
     */
    suspend fun deleteContact(contactId: String): Boolean = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return@withContext false
        }
        return@withContext try {
            val rows = context.contentResolver.delete(
                ContactsContract.RawContacts.CONTENT_URI,
                "${ContactsContract.RawContacts.CONTACT_ID} = ?",
                arrayOf(contactId)
            )
            rows > 0
        } catch (_: Exception) {
            false
        }
    }

    data class PhoneAnalysis(
        val country: String,
        val countryCode: String,
        val region: String,
        val carrier: String,
        val numberType: String,
        val spamScore: Int,
        val reportsCount: Int,
        val isSpam: Boolean
    )

    fun analyzePhoneNumber(rawNumber: String): PhoneAnalysis {
        val clean = rawNumber.replace(" ", "").replace("-", "").replace("(", "").replace(")", "").trim()

        val isEth = clean.startsWith("+251") || clean.startsWith("09") || clean.startsWith("07") || clean.startsWith("011")

        var country = "International"
        var countryCode = "+1"
        var region = "Unknown"
        var carrier = "Global Network"
        var numberType = "Mobile"
        var spamScore = 0
        var reportsCount = 0

        if (isEth) {
            country = "Ethiopia"
            countryCode = "+251"
            val localPart = when {
                clean.startsWith("+251") -> clean.substring(4)
                clean.startsWith("0") -> clean.substring(1)
                else -> clean
            }

            if (localPart.startsWith("9")) {
                carrier = "Ethio Telecom"
                numberType = "Mobile"
                region = "Addis Ababa / National"
            } else if (localPart.startsWith("7")) {
                carrier = "Safaricom Ethiopia"
                numberType = "Mobile"
                region = "National 4G/5G"
            } else if (localPart.startsWith("11")) {
                carrier = "Ethio Telecom Fixed"
                numberType = "Landline"
                region = "Addis Ababa Urban"
            } else {
                carrier = "Ethio Telecom Regional"
                numberType = "Regional Line"
                region = "Oromia / Amhara / SNNPR"
            }
        } else {
            when {
                clean.startsWith("+1") -> {
                    country = "United States / Canada"
                    countryCode = "+1"
                    region = "North America"
                    carrier = "AT&T / Verizon / T-Mobile"
                }
                clean.startsWith("+44") -> {
                    country = "United Kingdom"
                    countryCode = "+44"
                    region = "London / UK"
                    carrier = "BT / Vodafone UK"
                }
                clean.startsWith("+971") -> {
                    country = "United Arab Emirates"
                    countryCode = "+971"
                    region = "Dubai / Abu Dhabi"
                    carrier = "e& / du"
                }
                clean.startsWith("+254") -> {
                    country = "Kenya"
                    countryCode = "+254"
                    region = "Nairobi / Kenya"
                    carrier = "Safaricom Kenya"
                }
            }

            // Suspicious / high-risk international spoofing patterns
            if (clean.startsWith("+88") || clean.startsWith("+247") || clean.startsWith("+882")) {
                spamScore = 90
                reportsCount = 35
            }
        }

        val isSpam = spamScore >= 60

        return PhoneAnalysis(
            country = country,
            countryCode = countryCode,
            region = region,
            carrier = carrier,
            numberType = numberType,
            spamScore = spamScore,
            reportsCount = reportsCount,
            isSpam = isSpam
        )
    }

    fun getCallersFlow(): Flow<List<CallerInfo>> {
        return db.callerDao().getAllFlow().map { list ->
            list.map { it.toModel() }
        }
    }

    suspend fun updateCallerStatus(id: Long, status: CallerStatus) = withContext(Dispatchers.IO) {
        db.callerDao().updateStatus(id, status.name)
    }

    suspend fun lookupNumber(number: String): CallerInfo = withContext(Dispatchers.IO) {
        val clean = number.trim()
        val found = db.callerDao().findByNumber(clean)
        if (found != null) {
            return@withContext found.toModel()
        }

        val analysis = analyzePhoneNumber(clean)
        val entity = CallerEntity(
            phoneNumber = clean,
            contactName = resolveContactName(clean),
            country = analysis.country,
            countryCode = analysis.countryCode,
            region = analysis.region,
            carrier = analysis.carrier,
            numberType = analysis.numberType,
            spamScore = analysis.spamScore,
            reportsCount = analysis.reportsCount,
            isSpam = analysis.isSpam,
            status = CallerStatus.UNKNOWN.name,
            lastTimestamp = System.currentTimeMillis()
        )

        val id = db.callerDao().insert(entity)
        return@withContext entity.copy(id = id).toModel()
    }

    private fun resolveContactName(phoneNumber: String): String? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )
        return try {
            val cursor = context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    val idx = it.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                    if (idx >= 0) it.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun CallerEntity.toModel(): CallerInfo {
        val s = try { CallerStatus.valueOf(status) } catch (_: Exception) { CallerStatus.UNKNOWN }
        return CallerInfo(
            id = id,
            phoneNumber = phoneNumber,
            contactName = contactName,
            country = country,
            countryCode = countryCode,
            region = region,
            carrier = carrier,
            numberType = numberType,
            spamScore = spamScore,
            reportsCount = reportsCount,
            isSpam = isSpam,
            status = s,
            lastTimestamp = lastTimestamp
        )
    }
}
