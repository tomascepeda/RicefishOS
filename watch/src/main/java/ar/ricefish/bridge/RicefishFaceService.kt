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
                val night = FacePreferences.prefs(this@RicefishFaceService).getBoolean("night",false)
                val primary = if(night) 0xffaa2222.toInt() else Color.WHITE
                paint.color = if (ambient) primary else if(night) primary else FacePreferences.accent(this@RicefishFaceService)
                paint.textSize = w * .072f
                if (FacePreferences.analog(this@RicefishFaceService)) {
                    val radius = minOf(w,h)*.40f
                    paint.strokeCap = Paint.Cap.ROUND
                    paint.strokeWidth = w*.008f
                    for(i in 0 until 12) {
                        val angle = i*Math.PI/6
                        canvas.drawLine(x+(Math.sin(angle)*radius*.88).toFloat(),y-(Math.cos(angle)*radius*.88).toFloat(),x+(Math.sin(angle)*radius).toFloat(),y-(Math.cos(angle)*radius).toFloat(),paint)
                    }
                    fun hand(value:Double, length:Float, width:Float, color:Int) {
                        val angle=value*2*Math.PI
                        paint.color=color;paint.strokeWidth=width
                        canvas.drawLine(x,y,x+(Math.sin(angle)*length).toFloat(),y-(Math.cos(angle)*length).toFloat(),paint)
                    }
                    hand((zonedDateTime.hour%12+zonedDateTime.minute/60.0)/12,radius*.56f,w*.025f,primary)
                    hand(zonedDateTime.minute/60.0,radius*.82f,w*.017f,primary)
                    if(!ambient && FacePreferences.seconds(this@RicefishFaceService)) hand(zonedDateTime.second/60.0,radius*.9f,w*.006f,FacePreferences.accent(this@RicefishFaceService))
                    return
                }
                if(FacePreferences.date(this@RicefishFaceService)) canvas.drawText(zonedDateTime.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())), x, y-h*.16f, paint)
                paint.color = primary
                paint.textSize = w*.24f
                val pattern = if (DateFormat.is24HourFormat(this@RicefishFaceService)) "HH:mm" else "h:mm"
                canvas.drawText(zonedDateTime.format(DateTimeFormatter.ofPattern(pattern)), x, y+h*.075f, paint)
                val flight = if(ambient) "" else FaceWidget.label(this@RicefishFaceService,zonedDateTime)
                if (!ambient && flight.isNotEmpty()) {
                    paint.color = if(night) primary else 0xff0a84ff.toInt()
                    paint.textSize = w*.045f
                    while (paint.measureText(flight)>w*.80f && paint.textSize>w*.03f) paint.textSize *= .92f
                    canvas.drawText(flight, x, y+h*.25f, paint)
                } else if (!ambient && FacePreferences.seconds(this@RicefishFaceService)) {
                    paint.color = if(night) primary else 0xff98989d.toInt()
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
