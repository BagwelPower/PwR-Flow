package app.pwrflow.data.db

import java.util.UUID

/**
 * YKS subjects that are created on first launch. IDs are name-based UUIDs, so every install (and
 * a future sync server) agrees on them and importing a backup never duplicates the defaults.
 */
object DefaultSubjects {
    private val names = listOf(
        "turkce" to "Türkçe",
        "matematik" to "Matematik",
        "geometri" to "Geometri",
        "fizik" to "Fizik",
        "kimya" to "Kimya",
        "biyoloji" to "Biyoloji",
        "tarih" to "Tarih",
        "cografya" to "Coğrafya",
        "felsefe" to "Felsefe",
        "din" to "Din Kültürü",
        "edebiyat" to "Edebiyat",
        "yabanci_dil" to "Yabancı Dil",
    )

    fun idFor(key: String): String = UUID.nameUUIDFromBytes("pwrflow:subject:$key".toByteArray()).toString()

    fun create(now: Long): List<SubjectEntity> = names.mapIndexed { index, (key, name) ->
        SubjectEntity(id = idFor(key), name = name, sortOrder = index, createdAt = now, updatedAt = now)
    }
}
