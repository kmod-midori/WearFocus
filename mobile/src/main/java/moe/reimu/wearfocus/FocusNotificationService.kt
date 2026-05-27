package moe.reimu.wearfocus

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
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
import moe.reimu.wearfocus.common.FocusParam
import moe.reimu.wearfocus.common.ParamV2
import androidx.core.graphics.createBitmap

class FocusNotificationService : NotificationListenerService(),
    MessageClient.OnMessageReceivedListener,
    CapabilityClient.OnCapabilityChangedListener {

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
        capabilityClient.addLocalCapability("focusPhone")
            .addOnSuccessListener {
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


    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        if (extras.containsKey("miui.focus.param.custom")) {
            handleCustomNotification(sbn)
        } else if (extras.containsKey("miui.focus.param")) {
            handleStandardNotification(sbn)
        } else {
            Log.d(TAG, "key=${sbn.key} not a focus notification")
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        Log.d(TAG, "removed pkg=${sbn.packageName} key=${sbn.key}")
    }

    override fun onListenerConnected() {
        Log.d(TAG, "onListenerConnected")
    }

    override fun onMessageReceived(event: MessageEvent) {
        Log.i(TAG, "onMessageReceived ${event.path}")
    }

    fun handleStandardNotification(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        Log.d(
            TAG,
            "posted standard pkg=${sbn.packageName} key=${sbn.key}, extraKeys=${extras.keySet()}"
        )
        val parsed = FocusParam.parse(extras.getString("miui.focus.param")!!)
        return
    }

    fun handleCustomNotification(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        Log.d(
            TAG,
            "posted custom pkg=${sbn.packageName} key=${sbn.key}, extraKeys=${extras.keySet()}"
        )
        val parsed = ParamV2.parse(extras.getString("miui.focus.param.custom")!!)

        val rv = extras.getParcelable("miui.focus.rv", RemoteViews::class.java)
        val screenWidth = resources.displayMetrics.widthPixels
        val bitmap = rv?.let { renderRemoteViewsToBitmap(it, screenWidth, 480) }
        return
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
            val measureSpecWidth = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
            val measureSpecHeight = View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)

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
