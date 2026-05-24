package com.example.screencast

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.annotation.RequiresApi
import java.io.ByteArrayOutputStream
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer

class ScreenCastService : Service() {

    companion object {
        const val EXTRA_RESULT_CODE = "EXTRA_RESULT_CODE"
        const val EXTRA_DATA = "EXTRA_DATA"
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "sc_channel"
    }

    private var mediaProjection: MediaProjection? = null
    private var serverSocket: ServerSocket? = null
    private var isRunning = false

    private val port = 6000
    private var screenWidth = 1080
    private var screenHeight = 2400
    private var screenDpi = 320

    override fun onBind(intent: Intent?): IBinder? = null

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onStartCommand(
        intent: Intent?, flags: Int, startId: Int
    ): Int {
        createNotificationChannel()
        val notification = makeNotification()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, -1) ?: -1
        val data: Intent? = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_DATA)
        }

        if (data == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val rc = resultCode
        val d = data

        Thread {
            try {
                val mpManager = getSystemService(
                    Context.MEDIA_PROJECTION_SERVICE
                ) as MediaProjectionManager

                mediaProjection = mpManager.getMediaProjection(rc, d)

                if (mediaProjection == null) {
                    stopSelf()
                    return@Thread
                }

                // REQUIRED on Android 14+
                mediaProjection!!.registerCallback(
                    object : MediaProjection.Callback() {
                        override fun onStop() {
                            isRunning = false
                            serverSocket?.close()
                        }
                    },
                    Handler(Looper.getMainLooper())
                )

                detectResolution()
                isRunning = true
                startServer()

            } catch (e: Exception) {
                stopSelf()
            }
        }.start()

        return START_STICKY
    }

    private fun detectResolution() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            screenWidth = bounds.width()
            screenHeight = bounds.height()
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            screenWidth = metrics.widthPixels
            screenHeight = metrics.heightPixels
        }
        screenDpi = resources.displayMetrics.densityDpi

        if (screenWidth > 1080) {
            val ratio = 1080f / screenWidth
            screenWidth = 1080
            screenHeight = (screenHeight * ratio).toInt()
        }

        screenWidth = screenWidth and 1.inv()
        screenHeight = screenHeight and 1.inv()
    }

    private fun startServer() {
        try {
            serverSocket = ServerSocket(port)
            serverSocket?.reuseAddress = true

            while (isRunning) {
                val client = serverSocket?.accept() ?: break
                handleClient(client)
            }
        } catch (e: Exception) {
            // Server closed
        }
    }

    private fun handleClient(socket: Socket) {
        var imageReader: ImageReader? = null
        var virtualDisplay: android.hardware.display.VirtualDisplay? = null

        try {
            // Optimize socket for low latency
            socket.tcpNoDelay = true
            socket.sendBufferSize = 131072

            val output = socket.getOutputStream()

            // Send resolution immediately
            output.write("$screenWidth,$screenHeight\n".toByteArray())
            output.flush()

            // Buffer 3 = smoother capture
            imageReader = ImageReader.newInstance(
                screenWidth, screenHeight,
                PixelFormat.RGBA_8888, 3
            )

            virtualDisplay = mediaProjection?.createVirtualDisplay(
                "ScreenCast",
                screenWidth, screenHeight, screenDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader.surface, null, null
            )

            if (virtualDisplay == null) return

            // Warm up
            Thread.sleep(600)

            // Reuse objects every frame — reduces garbage collection
            val baos = ByteArrayOutputStream(200000)
            val sizeBuf = ByteBuffer.allocate(4)

            while (isRunning && !socket.isClosed) {
                val image = imageReader.acquireLatestImage()

                if (image == null) {
                    Thread.sleep(5)
                    continue
                }

                try {
                    val planes = image.planes
                    val buffer = planes[0].buffer
                    val pixelStride = planes[0].pixelStride
                    val rowStride = planes[0].rowStride
                    val rowPadding = rowStride - pixelStride * screenWidth
                    val bitmapWidth = screenWidth + rowPadding / pixelStride

                    val bitmap = Bitmap.createBitmap(
                        bitmapWidth, screenHeight,
                        Bitmap.Config.ARGB_8888
                    )
                    bitmap.copyPixelsFromBuffer(buffer)

                    val finalBitmap = if (bitmapWidth != screenWidth) {
                        Bitmap.createBitmap(
                            bitmap, 0, 0,
                            screenWidth, screenHeight
                        )
                    } else bitmap

                    baos.reset()
                    // Quality 70 = best balance
                    finalBitmap.compress(
                        Bitmap.CompressFormat.JPEG, 70, baos
                    )
                    val jpegData = baos.toByteArray()

                    sizeBuf.clear()
                    sizeBuf.putInt(jpegData.size)
                    output.write(sizeBuf.array())
                    output.write(jpegData)
                    output.flush()

                    if (finalBitmap != bitmap) finalBitmap.recycle()
                    bitmap.recycle()

                } finally {
                    image.close()
                }

                // 16ms = 60fps target
                Thread.sleep(16)
            }

        } catch (e: Exception) {
            // Client disconnected
        } finally {
            virtualDisplay?.release()
            imageReader?.close()
            try { socket.close() } catch (e: Exception) {}
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID, "ScreenCast Service",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(ch)
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun makeNotification(): Notification {
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("ScreenCast Active")
            .setContentText("Mirroring to PC...")
            .setSmallIcon(android.R.drawable.ic_menu_share)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        isRunning = false
        mediaProjection?.stop()
        serverSocket?.close()
        super.onDestroy()
    }
}