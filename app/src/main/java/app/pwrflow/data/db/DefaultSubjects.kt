package app.pwrflow.data.db

import app.pwrflow.domain.profile.StudyLevel
import java.util.UUID

/**
 * Built-in subjects. IDs are name-based UUIDs of a stable key, so every install (and a future sync
 * server) agrees on them, importing a backup never duplicates them, and a subject shared by several
 * levels (e.g. "matematik") keeps one id, so statistics continue across class levels.
 */
object DefaultSubjects {
    val names: Map<String, String> = linkedMapOf(
        "turkce" to "Türkçe",
        "matematik" to "Matematik",
        "geometri" to "Geometri",
        "fen" to "Fen Bilimleri",
        "sosyal" to "Sosyal Bilgiler",
        "inkilap" to "İnkılap Tarihi",
        "fizik" to "Fizik",
        "kimya" to "Kimya",
        "biyoloji" to "Biyoloji",
        "tarih" to "Tarih",
        "cografya" to "Coğrafya",
        "felsefe" to "Felsefe",
        "din" to "Din Kültürü",
        "edebiyat" to "Edebiyat",
        "yabanci_dil" to "Yabancı Dil",
        "ingilizce" to "İngilizce",
        "vatandaslik" to "Vatandaşlık",
        "guncel" to "Güncel Bilgiler",
        "mantik" to "Mantık",
    )

    fun idFor(key: String): String = UUID.nameUUIDFromBytes("pwrflow:subject:$key".toByteArray()).toString()

    /** Ids of every built-in subject, across all levels. */
    val allIds: Set<String> by lazy { names.keys.map(::idFor).toSet() }

    fun forLevel(level: StudyLevel, now: Long): List<SubjectEntity> = level.subjectKeys.mapIndexed { index, key ->
        SubjectEntity(id = idFor(key), name = names.getValue(key), sortOrder = index, createdAt = now, updatedAt = now)
    }

    /** Seed for new databases and the 1->2 migration (YKS, the only profile before levels existed). */
    fun create(now: Long): List<SubjectEntity> = forLevel(StudyLevel.LEGACY_DEFAULT, now)
}
