package app.pwrflow.data.repo

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.data.db.AppDatabase
import app.pwrflow.data.db.DefaultSubjects
import app.pwrflow.data.db.FocusSessionEntity
import app.pwrflow.data.settings.SettingsStore
import app.pwrflow.domain.profile.StudyLevel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileManagerTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsStore
    private lateinit var subjects: SubjectRepository
    private lateinit var manager: ProfileManager

    @Before
    fun setUp(): Unit = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        db.subjectDao().upsertAll(DefaultSubjects.create(0)) // what a fresh install seeds (YKS)
        settings = SettingsStore(context)
        subjects = SubjectRepository(db.subjectDao())
        manager = ProfileManager(settings, subjects, db.sessionDao(), db.taskDao())
    }

    @After
    fun tearDown() = db.close()

    private suspend fun activeNames() = subjects.observeSubjects().first().map { it.name }

    @Test
    fun switchingLevelSwapsDefaultsButKeepsCustomAndRenamedSubjects(): Unit = runBlocking {
        subjects.add("Paragraf")
        subjects.rename(DefaultSubjects.idFor("matematik"), "Mat")

        manager.setLevel(StudyLevel.GRADE_8)
        assertEquals(listOf("Türkçe", "Mat", "Fen Bilimleri", "İnkılap Tarihi", "Din Kültürü", "İngilizce", "Paragraf"), activeNames())
        assertEquals(StudyLevel.GRADE_8, settings.current().studyLevel)
        assertEquals("LGS", settings.current().examName)

        manager.setLevel(StudyLevel.GRADE_12)
        val names = activeNames()
        assertTrue("Fizik" in names && "Mat" in names && "Paragraf" in names)
        assertFalse("İnkılap Tarihi" in names)
        assertEquals("YKS", settings.current().examName)
    }

    @Test
    fun freshInstallAsksForTheLevel(): Unit = runBlocking {
        settings.clearStudyLevel()
        settings.replace(settings.current()) // no data, battery prompt never shown in this sandbox
        assertEquals(!settings.current().batteryPromptShown, manager.needsOnboarding())
    }

    @Test
    fun customExamNameIsKept(): Unit = runBlocking {
        settings.setExam("Matematik yazılısı", 21_000)
        manager.setLevel(StudyLevel.GRADE_6)
        assertEquals("Matematik yazılısı", settings.current().examName)
        assertEquals(21_000L, settings.current().examDateEpochDay)
    }

    @Test
    fun existingInstallsSkipOnboardingAndKeepYks(): Unit = runBlocking {
        db.sessionDao().upsert(FocusSessionEntity("s", 0, 1, 1, 1, 0, true, null, 0, 0))
        settings.clearStudyLevel()
        assertFalse(manager.needsOnboarding())
        assertEquals(StudyLevel.GRADUATE_YKS, settings.current().studyLevel)
    }
}
