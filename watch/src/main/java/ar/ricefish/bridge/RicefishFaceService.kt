package ar.ricefish.bridge

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.text.format.DateFormat
import android.view.SurfaceHolder
import androidx.wear.watchface.*
import androidx.wear.watchface.style.CurrentUserStyleRepository
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Wear OS 3-compatible native face; system owns ambient scheduling. */
class RicefishFaceService : WatchFaceService() {
    override suspend fun createWatchFace(
        surfaceHolder: SurfaceHolder,
        watchState: WatchState,
        complicationSlotsManager: ComplicationSlotsManager,
        currentUserStyleRepository: CurrentUserStyleRepository
    ): WatchFace {
        val renderer = object : Renderer.CanvasRenderer(
            surfaceHolder, currentUserStyleRepository, watchState, CanvasType.SOFTWARE, 1000L
        ) {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun render(canvas: Canvas, bounds: Rect, zonedDateTime: ZonedDateTime) {
                canvas.drawColor(Color.BLACK)
                val ambient = renderParameters.drawMode == DrawMode.AMBIENT
                val w = bounds.width().toFloat()
                val h = bounds.height().toFloat()
                val minute = zonedDateTime.minute
                val x = bounds.exactCenterX() + if (ambient) (minute % 3 - 1) * w * .018f else 0f
                val y = bounds.exactCenterY() + if (ambient) (minute / 3 % 3 - 1) * h * .018f else 0f
                paint.isAntiAlias = !ambient
                paint.style = Paint.Style.FILL
                paint.textAlign = Paint.Align.CENTER
                paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                paint.color = if (ambient) Color.WHITE else 0xff30d158.toInt()
                paint.textSize = w * .072f
                canvas.drawText(zonedDateTime.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())), x, y-h*.16f, paint)
                paint.color = Color.WHITE
                paint.textSize = w*.24f
                val pattern = if (DateFormat.is24HourFormat(this@RicefishFaceService)) "HH:mm" else "h:mm"
                canvas.drawText(zonedDateTime.format(DateTimeFormatter.ofPattern(pattern)), x, y+h*.075f, paint)
                if (!ambient) {
                    paint.color = 0xff98989d.toInt()
                    paint.textSize = w*.065f
                    canvas.drawText(zonedDateTime.format(DateTimeFormatter.ofPattern("ss")), x, y+h*.25f, paint)
                }
            }
            override fun renderHighlightLayer(canvas: Canvas, bounds: Rect, zonedDateTime: ZonedDateTime) {
                canvas.drawColor(renderParameters.highlightLayer?.backgroundTint ?: Color.TRANSPARENT)
            }
        }
        return WatchFace(WatchFaceType.DIGITAL, renderer)
    }
}
