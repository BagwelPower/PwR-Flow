package app.pwrflow.data.repo

import app.pwrflow.data.db.SessionDao
import app.pwrflow.data.db.TaskDao
import app.pwrflow.data.settings.SettingsStore
import app.pwrflow.domain.profile.StudyLevel

/** Applies a class level / target exam across subjects and settings. */
class ProfileManager(
    private val settings: SettingsStore,
    private val subjects: SubjectRepository,
    private val sessionDao: SessionDao,
    private val taskDao: TaskDao,
) {
    suspend fun setLevel(level: StudyLevel) {
        val current = settings.current()
        settings.setStudyLevel(level)
        subjects.applyLevel(level)
        // Follow the level's exam name unless the user typed their own.
        if (current.examName in StudyLevel.defaultExamNames) {
            settings.setExam(level.defaultExamName, current.examDateEpochDay)
        }
    }

    /**
     * True when the first-launch level question should be shown. Installs from before levels existed
     * (they already have data) silently keep their YKS setup instead.
     */
    suspend fun needsOnboarding(): Boolean {
        val current = settings.current()
        if (current.studyLevel != null) return false
        val hasData = current.batteryPromptShown ||
            sessionDao.getAllIncludingDeleted().isNotEmpty() ||
            taskDao.getAllIncludingDeleted().isNotEmpty()
        if (hasData) {
            settings.setStudyLevel(StudyLevel.LEGACY_DEFAULT)
            return false
        }
        return true
    }
}
