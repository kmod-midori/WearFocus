package moe.reimu.wearfocus.common

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

private val json = Json { ignoreUnknownKeys = true }

/** Top-level wrapper for the `miui.focus.param` notification extra. */
@Serializable
data class FocusParam(
    val protocol: Int? = null,
    val scene: String? = null,
    val ticker: String? = null,
    val content: String? = null,
    val timerType: Int? = null,
    val timerWhen: Long? = null,
    val timerSystemCurrent: Long? = null,
    val enableFloat: Boolean? = null,
    val updatable: Boolean? = null,
    @SerialName("param_v2") val paramV2: ParamV2? = null,
) {
    companion object {
        fun parse(raw: String): FocusParam = json.decodeFromString(raw)
    }
}

/**
 * Main HyperOS Focus notification payload (`param_v2`).
 *
 * Notification extra keys outside this object:
 * - `miui.focus.pics` (`Bundle`) — map of key → `Icon` referenced by [aodPic], [tickerPic], etc.
 * - `miui.focus.actions` (`Bundle`) — map of key → `Notification.Action` referenced by [ActionRef.action].
 * - `miui.focus.rvBar` (`RemoteViews`) — custom status-bar view for light mode.
 * - `miui.focus.rvBarNight` (`RemoteViews`) — custom status-bar view for dark mode.
 */
@Serializable
data class ParamV2(
    val protocol: Int? = null,

    /** 运营场景（数据统计）。Required. */
    val business: String,

    /**
     * 通知第一次出现时，是否自动显示展开态。
     * - `true`: 展开态
     * - `false`: 摘要态
     *
     * Default: `true`.
     */
    val islandFirstFloat: Boolean? = null,

    /**
     * 通知更新时，是否自动展开为展开态。
     * - `true`: 展开
     * - `false`: 不展开
     *
     * Default: `false`.
     */
    val enableFloat: Boolean? = null,

    /**
     * 通知默认消失时间，单位 min。
     *
     * Default: `720`.
     */
    val timeout: Int? = null,

    /**
     * 是否直接结束通知。针对 MIPUSH，值为 `true` 时触发移除通知。
     */
    val cancel: Boolean? = null,

    /**
     * 是否为持续性通知。
     *
     * Default: `false`.
     */
    val updatable: Boolean? = null,

    /**
     * 相同 notification id 被 cancel 后再次发送是否显示，前提 [updatable] = `true`。
     * 值为 `"reopen"` 或 `"close"`。
     *
     * Default: `"close"`.
     */
    val reopen: String? = null,

    /**
     * 应用焦点通知权限被关闭时退化为普通通知的处理方式。
     * - `false`: 通知正常显示不被过滤
     * - `true`: 通知后被过滤
     *
     * Default: `false`.
     */
    val filterWhenNoPermission: Boolean? = null,

    /** 订单号，MIPUSH 字段。 */
    val orderId: String? = null,

    /**
     * 本订单第几次更新通知，避免通知展示乱序。MIPUSH 实时更新类必传。
     */
    val sequence: Long? = null,

    /**
     * OS2 焦点通知状态栏显示文案。Required for method-one status bar display.
     */
    val ticker: String? = null,

    /**
     * OS2 焦点通知状态栏图标。不传默认为应用图标，自定义图标需要和 `miui.focus.pics` 参数对应。
     */
    val tickerPic: String? = null,

    /** 暗黑模式下图标。对应 `miui.focus.pics` 中的 key。 */
    val tickerPicDark: String? = null,

    /**
     * 息屏焦点通知显示文案。Required for AOD display.
     */
    val aodTitle: String? = null,

    /**
     * 息屏模式图标。不传默认为应用图标，自定义图标需要和 `miui.focus.pics` 参数对应。
     */
    val aodPic: String? = null,

    val highlightInfo: HighlightInfo? = null,
    val actions: List<ActionRef>? = null,

    /** 岛相关数据。Required. */
    @SerialName("param_island") val paramIsland: ParamIsland,

    val animTextInfo: AnimTextInfo? = null,
    val baseInfo: BaseInfo? = null,
    val hintInfo: HintInfo? = null,

    /** 额外信息，如汽车类型和颜色。 */
    val extraInfo: ExtraInfo? = null,
) {
    companion object {
        fun parse(raw: String): ParamV2 = json.decodeFromString(raw)
    }
}

@Serializable
data class TimerInfo(
    val timerType: Int,
    val timerWhen: Long,
    val timerSystemCurrent: Long,
)

@Serializable
data class HighlightInfo(
    val timerInfo: TimerInfo? = null,
    val subContent: String? = null,
    val colorSubContent: String? = null,
    val colorSubContentDark: String? = null,
    val picFunction: String? = null,
)

@Serializable
data class ActionRef(
    /** Key into the `miui.focus.actions` bundle. */
    val action: String,
)

/** 岛属性数据。 */
@Serializable
data class ParamIsland(
    /**
     * 岛属性。
     * - `1`: 信息展示为主
     * - `2`: 操作为主
     *
     * Default: `1`.
     */
    val islandProperty: Int? = null,

    /**
     * 通知更新时，但摘要态隐藏时，是否更新岛排序。
     * - `true`: 更新排序
     * - `false`: 不更新
     *
     * Default: `false`.
     */
    val islandOrder: Boolean? = null,

    val expandedTime: Int? = null,

    /**
     * 岛自动消失的时间，单位 s。
     *
     * Default: `3600`.
     */
    val islandTimeout: Int? = null,

    /**
     * 摘要态消失。
     * - `true`: 消失
     * - `false`: 不消失
     */
    val dismissIsland: Boolean? = null,

    /** 文字本强调色。 */
    val highlightColor: String? = null,

    /** 大岛内容。Structure varies per template; see template library PDF. */
    val bigIslandArea: JsonObject? = null,

    /** 小岛内容。Structure varies per template; see template library PDF. */
    val smallIslandArea: JsonObject? = null,

    val shareData: ShareData? = null,
)

@Serializable
data class ShareData(
    /** 拖拽时卡片上的展示图片。 */
    val pic: String,

    /** 拖拽时卡片上的标题文案。 */
    val title: String,

    /** 拖拽时卡片上的正文文案。 */
    val content: String,

    /** 分享内容。 */
    val shareContent: String,
)

// animTextInfo

@Serializable
data class AnimTextInfo(
    val timerInfo: TimerInfo? = null,
    val content: String? = null,
    val colorContent: String? = null,
    val colorContentDark: String? = null,
    val animIconInfo: AnimIconInfo? = null,
)

@Serializable
data class AnimIconInfo(
    val type: Int? = null,
    val src: String? = null,
    val autoplay: Boolean? = null,
)

// content

@Serializable
data class BaseInfo(
    val type: Int? = null,
    val title: String? = null,
    val content: String? = null,
    val colorTitle: String? = null,
)

@Serializable
data class HintInfo(
    val type: Int? = null,
    val title: String? = null,
    val actionInfo: ActionInfo? = null,
)

@Serializable
data class ActionInfo(
    val action: String? = null,
)

/** 额外信息。 */
@Serializable
data class ExtraInfo(
    /** 汽车类型。 */
    val carType: String? = null,

    /** 汽车颜色。 */
    val carColor: String? = null,
)
