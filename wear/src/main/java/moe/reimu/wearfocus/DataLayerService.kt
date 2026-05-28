package moe.reimu.wearfocus

import android.util.Log
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

class DataLayerService: WearableListenerService() {
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        super.onDataChanged(dataEvents)

        for (event in dataEvents) {
            val item = event.dataItem
            when (event.type) {
                DataEvent.TYPE_CHANGED -> {
                    Log.i(TAG, "Data item changed: ${item.uri}")
                    handleDataChanged(item)
                }
                DataEvent.TYPE_DELETED -> {
                    Log.i(TAG, "Data item deleted: ${item.uri}")
                    handleDataDeleted(item)
                }
            }
        }
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        super.onMessageReceived(messageEvent)
        Log.i(TAG, "Message received: ${messageEvent.path} from ${messageEvent.sourceNodeId}")
    }

    fun handleDataChanged(item: DataItem) {
        if (item.uri.path?.startsWith("/focus/notify/") == true) {
            val key = URLDecoder.decode(item.uri.lastPathSegment ?: return, StandardCharsets.UTF_8)
            val mapItem = DataMapItem.fromDataItem(item)
            val timestamp = mapItem.dataMap.getLong("timestamp")
            Log.i(TAG, "Focus notification received: key=$key timestamp=$timestamp")
        }
    }

    fun handleDataDeleted(item: DataItem) {
        if (item.uri.path?.startsWith("/focus/notify/") == true) {
            val key = URLDecoder.decode(item.uri.lastPathSegment ?: return, StandardCharsets.UTF_8)
            Log.i(TAG, "Focus notification deleted: key=$key")
        }
    }

    companion object {
        private const val TAG = "DataLayerService"
    }
}