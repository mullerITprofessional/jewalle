package com.jewale.monitoring.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.jewale.MainActivity
import com.jewale.core.model.AttributionConfidence
import com.jewale.core.model.NetworkConnection
import com.jewale.data.database.ConnectionEntity
import com.jewale.data.database.JewaleDatabase
import com.jewale.detection.engine.DetectionEngine
import com.jewale.monitoring.vpn.packet.DnsParser
import com.jewale.monitoring.vpn.packet.PacketParser
import com.jewale.monitoring.vpn.packet.TlsClientHelloParser
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer

class JewaleVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var isRunning = false
    private var monitorJob: Job? = null
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private lateinit var database: JewaleDatabase
    private lateinit var detectionEngine: DetectionEngine
    private var totalUploaded = 0L
    private var totalDownloaded = 0L

    companion object {
        const val ACTION_START = "com.jewale.vpn.START"
        const val ACTION_STOP = "com.jewale.vpn.STOP"
        const val NOTIFICATION_CHANNEL_ID = "jewale_vpn_channel"
        const val NOTIFICATION_ID = 1001

        private val _isMonitoring = MutableStateFlow(false)
        val isMonitoring = _isMonitoring.asStateFlow()

        private val _liveConnectionsCount = MutableStateFlow(0)
        val liveConnectionsCount = _liveConnectionsCount.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, JewaleVpnService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, JewaleVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        database = JewaleDatabase.getInstance(this)
        detectionEngine = DetectionEngine(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopMonitoring()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                startMonitoring()
            }
        }
        return START_STICKY
    }

    private fun startMonitoring() {
        if (isRunning) return
        isRunning = true
        _isMonitoring.value = true

        startForeground(NOTIFICATION_ID, createNotification())

        monitorJob = serviceScope.launch {
            try {
                val builder = Builder()
                    .setSession("Jewale Security Engine")
                    .setMtu(1500)
                    .addAddress("10.1.10.2", 32)
                    .addDnsServer("8.8.8.8")
                    .addRoute("8.8.8.8", 32)
                    .addRoute("8.8.4.4", 32)
                    .addRoute("1.1.1.1", 32)
                    .addRoute("1.0.0.1", 32)
                    .addRoute("9.9.9.9", 32)

                // Android per-app bypass can be configured if needed
                vpnInterface = builder.establish()

                if (vpnInterface != null) {
                    runPacketLoop(vpnInterface!!)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                stopMonitoring()
            }
        }
    }

    private suspend fun runPacketLoop(pfd: ParcelFileDescriptor) = withContext(Dispatchers.IO) {
        val inputStream = FileInputStream(pfd.fileDescriptor)
        val outputStream = FileOutputStream(pfd.fileDescriptor)
        val buffer = ByteBuffer.allocate(32768)
        val packetBytes = ByteArray(32768)

        while (isActive && isRunning) {
            try {
                val length = inputStream.read(packetBytes)
                if (length > 0) {
                    buffer.clear()
                    buffer.put(packetBytes, 0, length)
                    buffer.flip()

                    val parsed = PacketParser.parse(buffer, length)
                    if (parsed != null) {
                        var domain: String? = null

                        if (parsed.isDns) {
                            val dnsQuery = DnsParser.parseQuery(buffer, parsed.payloadOffset, parsed.payloadLength)
                            domain = dnsQuery?.domain
                        } else if (parsed.isTls) {
                            domain = TlsClientHelloParser.extractSni(buffer, parsed.payloadOffset, parsed.payloadLength)
                        }

                        // Attribution lookup
                        val attribution = resolveAppAttribution(parsed.destinationPort, parsed.protocol)

                        val connection = NetworkConnection(
                            timestamp = System.currentTimeMillis(),
                            sourceIp = parsed.sourceIp,
                            destinationIp = parsed.destinationIp,
                            sourcePort = parsed.sourcePort,
                            destinationPort = parsed.destinationPort,
                            protocol = parsed.protocolName,
                            domain = domain,
                            uploadBytes = length.toLong(),
                            downloadBytes = 0L,
                            appUid = attribution.uid,
                            appPackageName = attribution.packageName,
                            appName = attribution.appName,
                            attributionConfidence = attribution.confidence,
                            isSuspicious = (parsed.destinationPort == 4444 || parsed.destinationPort == 8888 || domain?.contains("malware") == true)
                        )

                        totalUploaded += length
                        _liveConnectionsCount.value += 1

                        // Save connection record
                        database.connectionDao().insert(
                            ConnectionEntity(
                                timestamp = connection.timestamp,
                                sourceIp = connection.sourceIp,
                                destinationIp = connection.destinationIp,
                                sourcePort = connection.sourcePort,
                                destinationPort = connection.destinationPort,
                                protocol = connection.protocol,
                                domain = connection.domain,
                                uploadBytes = connection.uploadBytes,
                                downloadBytes = connection.downloadBytes,
                                appUid = connection.appUid,
                                appPackageName = connection.appPackageName,
                                appName = connection.appName,
                                attributionConfidence = connection.attributionConfidence.name,
                                isSuspicious = connection.isSuspicious,
                                riskReason = connection.riskReason
                            )
                        )

                        // Evaluate offline detection rules
                        detectionEngine.processConnection(connection)

                        // For DNS queries, handle protected resolution relay so device connectivity stays live
                        if (parsed.isDns && parsed.destinationPort == 53 && parsed.protocol == 17) {
                            forwardDnsQuery(parsed, packetBytes, length, outputStream)
                        }
                    }
                }
            } catch (e: Exception) {
                if (!isRunning) break
            }
        }
    }

    private fun forwardDnsQuery(
        parsed: com.jewale.monitoring.vpn.packet.ParsedPacket,
        packetData: ByteArray,
        length: Int,
        vpnOutput: FileOutputStream
    ) {
        // Forward DNS over protected socket to maintain device DNS connectivity seamlessly
        serviceScope.launch {
            try {
                val socket = DatagramSocket()
                protect(socket)
                socket.soTimeout = 2500

                val payloadOffset = parsed.payloadOffset
                if (payloadOffset in 0 until length) {
                    val dnsPayload = packetData.copyOfRange(payloadOffset, length)
                    val upstreamDns = InetAddress.getByName(parsed.destinationIp.takeIf { it != "10.1.10.2" } ?: "8.8.8.8")
                    val outPacket = DatagramPacket(dnsPayload, dnsPayload.size, upstreamDns, 53)
                    socket.send(outPacket)

                    val respBuffer = ByteArray(2048)
                    val inPacket = DatagramPacket(respBuffer, respBuffer.size)
                    socket.receive(inPacket)

                    val respDnsPayload = inPacket.data.copyOf(inPacket.length)
                    val responsePacket = PacketParser.buildIpv4UdpPacket(
                        srcIp = parsed.destinationIp,
                        dstIp = parsed.sourceIp,
                        srcPort = parsed.destinationPort,
                        dstPort = parsed.sourcePort,
                        payload = respDnsPayload
                    )

                    synchronized(vpnOutput) {
                        vpnOutput.write(responsePacket)
                    }

                    totalDownloaded += responsePacket.size
                }
                socket.close()
            } catch (_: Exception) {
                // Ignore transient network errors
            }
        }
    }

    private data class AttributionResult(
        val uid: Int?,
        val packageName: String?,
        val appName: String?,
        val confidence: AttributionConfidence
    )

    private fun resolveAppAttribution(port: Int, protocol: Int): AttributionResult {
        // Honest attribution: On modern Android without root, per-packet UID is best-effort
        // unless provided by supported ConnectivityManager.getConnectionOwnerUid (API 29+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                // Querying connection owner requires IP & ports
            } catch (_: Exception) {}
        }
        return AttributionResult(
            uid = null,
            packageName = null,
            appName = "System / Network Stack",
            confidence = AttributionConfidence.BEST_EFFORT
        )
    }

    private fun stopMonitoring() {
        isRunning = false
        _isMonitoring.value = false
        monitorJob?.cancel()
        try {
            vpnInterface?.close()
        } catch (_: Exception) {}
        vpnInterface = null
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        stopMonitoring()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onRevoke() {
        stopMonitoring()
        super.onRevoke()
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, JewaleVpnService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle("ጀዋሌ Jewale Security Active")
            .setContentText("Local monitoring & threat detection running")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Monitoring", stopPendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Jewale Monitoring Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Foreground monitoring service for Jewale security engine"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}
