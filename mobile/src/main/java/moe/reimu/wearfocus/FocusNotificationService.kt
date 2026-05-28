package moe.reimu.wearfocus

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.RemoteViews
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.CapabilityInfo
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Node
import com.google.android.gms.wearable.Wearable
import androidx.core.graphics.createBitmap
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.PutDataMapRequest
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPOutputStream

class FocusNotificationService : NotificationListenerService(),
    MessageClient.OnMessageReceivedListener, CapabilityClient.OnCapabilityChangedListener {

    private val messageClient by lazy { Wearable.getMessageClient(this) }
    private val capabilityClient by lazy { Wearable.getCapabilityClient(this) }

    private val nodesLock = Any()
    private var nodes = setOf<Node>()

    private lateinit var windowManager: WindowManager

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WindowManager::class.java)

        messageClient.addListener(this)

        capabilityClient.addListener(this, "focusWear")
        capabilityClient.addLocalCapability("focusPhone").addOnSuccessListener {
            Log.i(TAG, "Wear capability added")
        }.addOnFailureListener {
            Log.e(TAG, "Failed to add wear capability", it)
        }
        capabilityClient.getCapability("focusWear", CapabilityClient.FILTER_REACHABLE)
            .addOnSuccessListener {
                onCapabilityChanged(it)
            }.addOnFailureListener {
                Log.e(TAG, "Failed to query nodes", it)
            }
    }

    override fun onDestroy() {
        super.onDestroy()

        messageClient.removeListener(this)

        capabilityClient.removeListener(this)
        capabilityClient.removeLocalCapability("focusPhone").addOnSuccessListener {
            Log.e(TAG, "Wear capability removed")
        }.addOnFailureListener {
            Log.e(TAG, "Failed to remove wear capability", it)
        }
    }


    @OptIn(DelicateCoroutinesApi::class)
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        GlobalScope.launch(Dispatchers.IO) {
            val extras = sbn.notification.extras
            try {
                if (extras.containsKey("miui.focus.param.custom")) {
                    handleCustomNotification(sbn)
                } else if (extras.containsKey("miui.focus.param")) {
                    handleStandardNotification(sbn)
                } else {
                    Log.d(TAG, "key=${sbn.key} not a focus notification")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to handle notification key=${sbn.key}", e)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        Log.d(TAG, "removed pkg=${sbn.packageName} key=${sbn.key}")
    }

    override fun onListenerConnected() {
        Log.d(TAG, "onListenerConnected")
        getActiveNotifications().forEach { onNotificationPosted(it) }
    }

    override fun onMessageReceived(event: MessageEvent) {
        Log.i(TAG, "onMessageReceived ${event.path}")
    }

    suspend fun handleStandardNotification(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        Log.d(
            TAG,
            "posted standard pkg=${sbn.packageName} key=${sbn.key}, extraKeys=${extras.keySet()}"
        )
        handleFocusNotification(sbn, extras.getString("miui.focus.param")!!)
    }

    suspend fun handleCustomNotification(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        Log.d(
            TAG, "posted custom pkg=${sbn.packageName} key=${sbn.key}, extraKeys=${extras.keySet()}"
        )

        /*
        val rv = extras.getParcelable("miui.focus.rv", RemoteViews::class.java)
        val screenWidth = resources.displayMetrics.widthPixels
        val bitmap = rv?.let { renderRemoteViewsToBitmap(it, screenWidth, 480) }
         */

        handleFocusNotification(
            sbn, "{\"param_v2\":${extras.getString("miui.focus.param.custom")!!}}"
        )
    }

    suspend fun handleFocusNotification(sbn: StatusBarNotification, param: String) {
        val extras = sbn.notification.extras

        val gzipParam = ByteArrayOutputStream().use { byteStream ->
            GZIPOutputStream(byteStream).use { gzipStream ->
                gzipStream.write(param.toByteArray())
            }
            byteStream.toByteArray()
        }

        val path = "/focus/notify/${URLEncoder.encode(sbn.key, StandardCharsets.UTF_8)}"
        val req = PutDataMapRequest.create(path).setUrgent()
        req.dataMap.putString("packageName", sbn.packageName)
        req.dataMap.putByteArray("gzipParam", gzipParam)
        req.dataMap.putLong("postTime", sbn.postTime)
        req.dataMap.putLong("timestamp", System.currentTimeMillis())

        extras.getParcelable("miui.focus.pics", Bundle::class.java)?.let { bundle ->
            for (key in bundle.keySet()) {
                val icon = bundle.getParcelable(key, Icon::class.java)!!
                icon.loadDrawable(this)?.let {
                    var width = it.intrinsicWidth
                    var height = it.intrinsicHeight
                    if (width == -1) width = 48
                    if (height == -1) height = 48

                    val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    it.setBounds(0, 0, canvas.width, canvas.height)
                    it.draw(canvas)

                    val stream = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSLESS, 100, stream)
                    req.dataMap.putAsset(key, Asset.createFromBytes(stream.toByteArray()))
                }
            }
        }

        val dataItem = Wearable.getDataClient(this).putDataItem(req.asPutDataRequest()).await()
        Log.i(TAG, "Data item sent: ${dataItem.uri}")
    }

    override fun onCapabilityChanged(info: CapabilityInfo) {
        synchronized(nodesLock) {
            nodes = info.nodes.filter { it.isNearby }.toSet()
            Log.i(TAG, "Got nodes: $nodes")
        }
    }


    fun renderRemoteViewsToBitmap(remoteViews: RemoteViews, width: Int, height: Int): Bitmap? {
        try {
            // 1. Inflate the RemoteViews into a dummy parent view
            val dummyParent = FrameLayout(this)
            val inflatedView = remoteViews.apply(this, dummyParent)

            // 2. Specify layout dimensions (e.g., Widget standard size)
            val measureSpecWidth = View.MeasureSpec.makeMeasureSpec(
                width, View.MeasureSpec.EXACTLY
            )
            val measureSpecHeight = View.MeasureSpec.makeMeasureSpec(
                height, View.MeasureSpec.AT_MOST
            )

            inflatedView.measure(measureSpecWidth, measureSpecHeight)
            inflatedView.layout(0, 0, inflatedView.measuredWidth, inflatedView.measuredHeight)

            // 3. Create a Bitmap and Canvas to draw the view
            val bitmap = createBitmap(inflatedView.measuredWidth, inflatedView.measuredHeight)
            val canvas = Canvas(bitmap)

            // Optional: Set a background color if your RemoteViews are transparent
            canvas.drawColor(Color.TRANSPARENT)

            // 4. Draw the view onto the canvas
            inflatedView.draw(canvas)

            return bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    companion object {
        private const val TAG = "FocusNotifService"
    }
}
