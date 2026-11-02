package fr.enssat.kanaquiz.agrosboi_eclugery.data.model

data class Kanji(
    val character: String,
    val grade: Int?,
    val meanings: List<String>,
    val readings: List<String>
)