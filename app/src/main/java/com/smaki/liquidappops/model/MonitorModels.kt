package com.smaki.liquidappops.model

enum class MonitorEventType(val label: String) {
    ACCESS("权限放行"),
    REJECT("拦截拒绝"),
    NETWORK("联网活动")
}

data class BehaviorEvent(
    val id: String,
    val timestampMs: Long,
    val relativeTimeText: String,
    val packageName: String,
    val appName: String,
    val uid: Int,
    val eventType: MonitorEventType,
    val opName: String,
    val title: String,
    val category: String,
    val isBackground: Boolean,
    val detail: String
)

data class AppOffenderStat(
    val packageName: String,
    val appName: String,
    val uid: Int,
    val totalCount: Int,
    val backgroundCount: Int,
    val rejectCount: Int,
    val networkCount: Int,
    val latestTimestampMs: Long,
    val latestRelativeText: String,
    val topOps: List<String>
)

data class NetworkSocketRecord(
    val uid: Int,
    val packageName: String,
    val appName: String,
    val protocol: String,
    val localAddress: String,
    val remoteAddress: String,
    val remotePort: Int,
    val stateLabel: String
)
