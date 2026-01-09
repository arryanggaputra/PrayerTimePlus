package app.prayertimeplus.com.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TimingsResponse(
    val code: Int,
    val status: String,
    val data: TimingData?
)

@Serializable
data class TimingData(
    val timings: Map<String, String>
)
