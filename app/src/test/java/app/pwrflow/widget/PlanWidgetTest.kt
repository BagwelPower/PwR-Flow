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
import app.pwrflow.domain.goal.PlanRow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "tr-xhdpi")
class PlanWidgetTest {
    private val context = ApplicationProvider.getApplicationContext<PwrFlowApp>()

    private fun inflate(model: PlanWidgetModel, name: String): View {
        val parent = FrameLayout(context)
        val view = PlanWidget.build(context, model).apply(context, parent)
        val w = (250 * context.resources.displayMetrics.density).toInt()
        val h = (160 * context.resources.displayMetrics.density).toInt()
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
    fun showsTodaysRowsAndTotal() {
        val model = PlanWidgetModel(
            listOf(
                "Matematik" to PlanRow("m", 90, 95),
                "Türkçe" to PlanRow("t", 60, 20),
                "Fizik" to PlanRow("f", 45, 0),
                "Kimya" to PlanRow("k", 30, 0),
                "Biyoloji" to PlanRow("b", 30, 0),
            ),
        )
        val view = inflate(model, "widget_plan_tr")
        assertEquals("1 sa 55 dk / 4 sa 15 dk", view.findViewById<TextView>(R.id.plan_total).text.toString())
        assertEquals("✓ Matematik", view.findViewById<TextView>(R.id.plan_name0).text.toString())
        assertEquals("20 dk / 1 sa", view.findViewById<TextView>(R.id.plan_value1).text.toString())
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.plan_row2).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.plan_row3).visibility)
        assertEquals("+2 ders daha", view.findViewById<TextView>(R.id.plan_more).text.toString())
        assertEquals(View.GONE, view.findViewById<View>(R.id.plan_empty).visibility)
    }

    @Test
    fun emptyPlanInvitesToMakeOne() {
        val view = inflate(PlanWidgetModel(emptyList()), "widget_plan_empty_tr")
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.plan_empty).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.plan_row0).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.plan_more).visibility)
    }
}
