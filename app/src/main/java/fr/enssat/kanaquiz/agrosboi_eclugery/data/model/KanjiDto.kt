package fr.enssat.kanaquiz.agrosboi_eclugery.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class KanjiDto(
    val grade: Int? = null,
    val meanings: List<String>? = null,

    @SerialName("readings_on")
    val readingsOn: List<String>? = null,

    @SerialName("readings_kun")
    val readingsKun: List<String>? = null
)