package app.pwrflow.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.PwrFlowApp
import app.pwrflow.R
import app.pwrflow.domain.timer.Phase
import app.pwrflow.domain.timer.TimerState
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "tr-xhdpi")
class FocusWidgetTest {
    private val context = ApplicationProvider.getApplicationContext<PwrFlowApp>()

    private fun inflate(model: WidgetModel, name: String): View {
        val parent = FrameLayout(context)
        val view = FocusWidget.build(context, model).apply(context, parent)
        val w = (250 * context.resources.displayMetrics.density).toInt()
        val h = (110 * context.resources.displayMetrics.density).toInt()
        view.layoutParams = ViewGroup.LayoutParams(w, h)
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File("build/screenshots").mkdirs()
        File("build/screenshots/$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return view
    }

    @Test
    fun idleShowsTodayAndStart() {
        val view = inflate(WidgetModel(state = null, todaySec = 2 * 3600 + 10 * 60, goalMinutes = 240, now = 0, streakDays = 5), "widget_idle_tr")
        assertEquals("🔥 5 · bugün · hedef 4 sa", view.findViewById<TextView>(R.id.widget_subtitle).text.toString())
        assertEquals("2 sa 10 dk", view.findViewById<TextView>(R.id.widget_today).text.toString())
        assertEquals("Başlat", view.findViewById<TextView>(R.id.widget_button).text.toString())
        assertEquals(View.GONE, view.findViewById<View>(R.id.widget_countdown).visibility)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_progress).visibility)
    }

    @Test
    fun runningShowsCountdown() {
        val state = TimerState(Phase.FOCUS, "s", startedAt = 0, plannedDurationMs = 25 * 60_000L)
        val view = inflate(WidgetModel(state = state, todaySec = 3600, goalMinutes = 0, now = 10 * 60_000L), "widget_running_tr")
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_countdown).visibility)
        assertEquals("Odaklanma", view.findViewById<TextView>(R.id.widget_subtitle).text.toString())
        assertEquals("Aç", view.findViewById<TextView>(R.id.widget_button).text.toString())
        assertEquals(View.GONE, view.findViewById<View>(R.id.widget_progress).visibility)
    }
}
