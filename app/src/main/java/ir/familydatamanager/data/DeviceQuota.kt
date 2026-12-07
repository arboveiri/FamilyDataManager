package ir.familydatamanager.data

data class DeviceQuota(
    val id: String,
    val name: String,
    val dailyLimitBytes: Long,
    val usedBytes: Long,
    val dayKey: String = java.time.LocalDate.now().toString()
)
