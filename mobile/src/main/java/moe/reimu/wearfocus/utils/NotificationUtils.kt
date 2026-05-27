package moe.reimu.wearfocus.utils

import android.app.Notification

fun Notification.isMiuiFocus(): Boolean {
    val extras = this.extras ?: return false
    return extras.containsKey("miui.focus.param") || extras.containsKey("miui.focus.param.custom")
}