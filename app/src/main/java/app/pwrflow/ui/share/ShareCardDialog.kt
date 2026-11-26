package app.pwrflow.ui.share

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import app.pwrflow.R
import app.pwrflow.domain.stats.StatsSummary
import app.pwrflow.ui.components.BreakdownRow
import app.pwrflow.ui.theme.ChartPalette
import kotlinx.coroutines.launch

@Composable
fun ShareCardDialog(
    summary: StatsSummary,
    palette: ChartPalette,
    subjectRows: List<BreakdownRow>,
    showSubjects: Boolean,
    onShowSubjects: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var busy by remember { mutableStateOf(false) }
    val savedMsg = stringResource(R.string.share_saved)
    val failedMsg = stringResource(R.string.share_failed)
    val chooserTitle = stringResource(R.string.share_chooser)

    suspend fun renderBitmap(): Bitmap = layer.toImageBitmap().asAndroidBitmap()
        .let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }

    fun save() = scope.launch {
        busy = true
        val ok = runCatching { ImageExport.saveToGallery(context, renderBitmap()) }.getOrDefault(false)
        busy = false
        Toast.makeText(context, if (ok) savedMsg else failedMsg, Toast.LENGTH_SHORT).show()
    }

    // Android 8-9 need the legacy storage permission to write into Pictures/.
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) save() else Toast.makeText(context, failedMsg, Toast.LENGTH_SHORT).show()
    }

    fun onSaveClicked() {
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else save()
    }

    fun onShareClicked() = scope.launch {
        busy = true
        runCatching { context.startActivity(ImageExport.shareIntent(context, renderBitmap(), chooserTitle)) }
            .onFailure { Toast.makeText(context, failedMsg, Toast.LENGTH_SHORT).show() }
        busy = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Color(0xF0101418))
                .safeDrawingPadding()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val density = LocalDensity.current
                val cardDensity = Density(CARD_DENSITY, 1f)
                val cardWidthPx = with(cardDensity) { CARD_WIDTH.toPx() }
                val cardHeightPx = with(cardDensity) { CARD_HEIGHT.toPx() }
                val scale = minOf(constraints.maxWidth / cardWidthPx, constraints.maxHeight / cardHeightPx)
                Box(
                    Modifier
                        .size(with(density) { (cardWidthPx * scale).toDp() }, with(density) { (cardHeightPx * scale).toDp() })
                        .clip(RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    // The card is laid out at a fixed density so the exported image is always
                    // 1080x1920 with identical layout on every device; it is only scaled for preview.
                    CompositionLocalProvider(LocalDensity provides cardDensity) {
                        ShareCard(
                            summary = summary,
                            palette = palette,
                            subjectRows = if (showSubjects) subjectRows else emptyList(),
                            modifier = Modifier
                                .requiredSize(CARD_WIDTH, CARD_HEIGHT)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .drawWithContent {
                                    layer.record { this@drawWithContent.drawContent() }
                                    drawLayer(layer)
                                },
                        )
                    }
                }
            }

            if (subjectRows.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .toggleable(value = showSubjects, role = Role.Switch, onValueChange = onShowSubjects),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.share_show_subjects), color = Color.White, modifier = Modifier.weight(1f))
                    Switch(checked = showSubjects, onCheckedChange = null)
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(onClick = ::onSaveClicked, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Download, null, Modifier.size(18.dp))
                    Text(stringResource(R.string.share_save), Modifier.padding(start = 6.dp), maxLines = 1)
                }
                Button(onClick = { onShareClicked() }, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Share, null, Modifier.size(18.dp))
                    Text(stringResource(R.string.share_share), Modifier.padding(start = 6.dp), maxLines = 1)
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(0.8f)) {
                    Icon(Icons.Outlined.Close, null, Modifier.size(18.dp), tint = Color.White)
                    Text(stringResource(R.string.share_close), Modifier.padding(start = 6.dp), color = Color.White, maxLines = 1)
                }
            }
        }
    }
}
