package blbl.cat3399.aerial.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class GlassIcon {
    Home,
    Dynamic,
    Bangumi,
    Live,
    Search,
    Person,
    Settings,
    Play,
    Pause,
    SkipNext,
    Dolby,
    Audio,
    Danmaku,
    Subtitle,
    Speed,
    Quality,
    ThumbUp,
    Coin,
    Star,
    Back,
    Refresh,
    Check,
    List,
    History,
    Clock,
}

@Composable
fun GlassGlyph(
    icon: GlassIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (w * 0.095f).coerceAtLeast(1.6f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (icon) {
            GlassIcon.Home -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.48f)
                    moveTo(w * 0.24f, h * 0.44f)
                    lineTo(w * 0.24f, h * 0.84f)
                    lineTo(w * 0.76f, h * 0.84f)
                    lineTo(w * 0.76f, h * 0.44f)
                }
                drawPath(p, tint, style = stroke)
            }

            GlassIcon.Dynamic -> {
                drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.26f, h * 0.74f))
                drawArc(
                    color = tint,
                    startAngle = -90f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(-w * 0.20f, h * 0.36f),
                    size = Size(w * 0.88f, h * 0.88f),
                    style = stroke,
                )
                drawArc(
                    color = tint,
                    startAngle = -90f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(-w * 0.48f, h * 0.12f),
                    size = Size(w * 1.42f, h * 1.42f),
                    style = stroke,
                )
            }

            GlassIcon.Bangumi -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.20f),
                    size = Size(w * 0.72f, h * 0.60f),
                    cornerRadius = CornerRadius(w * 0.14f),
                    style = stroke,
                )
                val tri = Path().apply {
                    moveTo(w * 0.43f, h * 0.37f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.43f, h * 0.63f)
                    close()
                }
                drawPath(tri, tint)
            }

            GlassIcon.Live -> {
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.50f, h * 0.50f))
                drawArc(tint, -45f, 90f, false, Offset(w * 0.24f, h * 0.24f), Size(w * 0.52f, h * 0.52f), style = stroke)
                drawArc(tint, 135f, 90f, false, Offset(w * 0.24f, h * 0.24f), Size(w * 0.52f, h * 0.52f), style = stroke)
                drawArc(tint, -45f, 90f, false, Offset(w * 0.10f, h * 0.10f), Size(w * 0.80f, h * 0.80f), style = stroke)
                drawArc(tint, 135f, 90f, false, Offset(w * 0.10f, h * 0.10f), Size(w * 0.80f, h * 0.80f), style = stroke)
            }

            GlassIcon.Search -> {
                drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.44f, h * 0.44f), style = stroke)
                drawLine(tint, Offset(w * 0.65f, h * 0.65f), Offset(w * 0.86f, h * 0.86f), strokeWidth = sw, cap = StrokeCap.Round)
            }

            GlassIcon.Person -> {
                drawCircle(tint, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.32f), style = stroke)
                drawArc(
                    color = tint,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.56f),
                    size = Size(w * 0.64f, h * 0.52f),
                    style = stroke,
                )
            }

            GlassIcon.Settings -> {
                drawLine(tint, Offset(w * 0.16f, h * 0.30f), Offset(w * 0.84f, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.70f), Offset(w * 0.84f, h * 0.70f), sw, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.36f, h * 0.30f))
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.66f, h * 0.50f))
                drawCircle(tint, radius = w * 0.09f, center = Offset(w * 0.44f, h * 0.70f))
            }

            GlassIcon.Play -> {
                val tri = Path().apply {
                    moveTo(w * 0.28f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.82f)
                    close()
                }
                drawPath(tri, tint)
            }

            GlassIcon.Pause -> {
                drawRoundRect(tint, Offset(w * 0.24f, h * 0.20f), Size(w * 0.18f, h * 0.60f), CornerRadius(w * 0.06f))
                drawRoundRect(tint, Offset(w * 0.58f, h * 0.20f), Size(w * 0.18f, h * 0.60f), CornerRadius(w * 0.06f))
            }

            GlassIcon.SkipNext -> {
                val tri = Path().apply {
                    moveTo(w * 0.20f, h * 0.22f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.20f, h * 0.78f)
                    close()
                }
                drawPath(tri, tint)
                drawRoundRect(tint, Offset(w * 0.70f, h * 0.22f), Size(w * 0.12f, h * 0.56f), CornerRadius(w * 0.04f))
            }

            GlassIcon.Dolby -> {
                // Iconic Dolby Double-D glyph
                val leftD = Path().apply {
                    moveTo(w * 0.14f, h * 0.22f)
                    lineTo(w * 0.28f, h * 0.22f)
                    cubicTo(w * 0.48f, h * 0.22f, w * 0.48f, h * 0.78f, w * 0.28f, h * 0.78f)
                    lineTo(w * 0.14f, h * 0.78f)
                    close()
                }
                val rightD = Path().apply {
                    moveTo(w * 0.86f, h * 0.22f)
                    lineTo(w * 0.72f, h * 0.22f)
                    cubicTo(w * 0.52f, h * 0.22f, w * 0.52f, h * 0.78f, w * 0.72f, h * 0.78f)
                    lineTo(w * 0.86f, h * 0.78f)
                    close()
                }
                drawPath(leftD, tint)
                drawPath(rightD, tint)
            }

            GlassIcon.Audio -> {
                // Crisp 3-bar soundwave icon for Hi-Res / 192K / 132K non-Dolby tracks
                drawLine(tint, Offset(w * 0.24f, h * 0.36f), Offset(w * 0.24f, h * 0.64f), sw * 1.15f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.80f), sw * 1.15f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.76f, h * 0.32f), Offset(w * 0.76f, h * 0.68f), sw * 1.15f, StrokeCap.Round)
            }

            GlassIcon.Danmaku -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.22f), Size(w * 0.76f, h * 0.56f), CornerRadius(w * 0.12f), style = stroke)
                drawLine(tint, Offset(w * 0.26f, h * 0.42f), Offset(w * 0.62f, h * 0.42f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.42f, h * 0.58f), Offset(w * 0.74f, h * 0.58f), sw, StrokeCap.Round)
            }

            GlassIcon.Subtitle -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.22f), Size(w * 0.76f, h * 0.56f), CornerRadius(w * 0.12f), style = stroke)
                drawLine(tint, Offset(w * 0.24f, h * 0.58f), Offset(w * 0.52f, h * 0.58f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.62f, h * 0.58f), Offset(w * 0.76f, h * 0.58f), sw, StrokeCap.Round)
            }

            GlassIcon.Speed -> {
                drawArc(tint, 150f, 240f, false, Offset(w * 0.14f, h * 0.18f), Size(w * 0.72f, h * 0.72f), style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.54f), Offset(w * 0.70f, h * 0.34f), sw, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.54f))
            }

            GlassIcon.Quality -> {
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.22f), Size(w * 0.72f, h * 0.56f), CornerRadius(w * 0.12f), style = stroke)
                drawLine(tint, Offset(w * 0.32f, h * 0.38f), Offset(w * 0.32f, h * 0.62f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.38f), Offset(w * 0.68f, h * 0.62f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), sw, StrokeCap.Round)
            }

            GlassIcon.ThumbUp -> {
                val p = Path().apply {
                    moveTo(w * 0.36f, h * 0.44f)
                    lineTo(w * 0.50f, h * 0.18f)
                    lineTo(w * 0.58f, h * 0.24f)
                    lineTo(w * 0.54f, h * 0.42f)
                    lineTo(w * 0.80f, h * 0.42f)
                    lineTo(w * 0.74f, h * 0.80f)
                    lineTo(w * 0.36f, h * 0.80f)
                    close()
                }
                drawPath(p, tint, style = stroke)
                drawLine(tint, Offset(w * 0.22f, h * 0.46f), Offset(w * 0.22f, h * 0.80f), sw * 1.2f, StrokeCap.Round)
            }

            GlassIcon.Coin -> {
                drawCircle(tint, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.32f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
            }

            GlassIcon.Star -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.61f, h * 0.38f)
                    lineTo(w * 0.86f, h * 0.42f)
                    lineTo(w * 0.68f, h * 0.60f)
                    lineTo(w * 0.72f, h * 0.84f)
                    lineTo(w * 0.50f, h * 0.72f)
                    lineTo(w * 0.28f, h * 0.84f)
                    lineTo(w * 0.32f, h * 0.60f)
                    lineTo(w * 0.14f, h * 0.42f)
                    lineTo(w * 0.39f, h * 0.38f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }

            GlassIcon.Back -> {
                val p = Path().apply {
                    moveTo(w * 0.62f, h * 0.20f)
                    lineTo(w * 0.32f, h * 0.50f)
                    lineTo(w * 0.62f, h * 0.80f)
                }
                drawPath(p, tint, style = stroke)
            }

            GlassIcon.Refresh -> {
                drawArc(tint, -40f, 290f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = stroke)
                val arrow = Path().apply {
                    moveTo(w * 0.72f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.32f)
                    lineTo(w * 0.64f, h * 0.34f)
                }
                drawPath(arrow, tint, style = stroke)
            }

            GlassIcon.Check -> {
                val p = Path().apply {
                    moveTo(w * 0.20f, h * 0.52f)
                    lineTo(w * 0.42f, h * 0.74f)
                    lineTo(w * 0.82f, h * 0.28f)
                }
                drawPath(p, tint, style = stroke)
            }

            GlassIcon.List -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.30f), Offset(w * 0.82f, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.20f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.20f, h * 0.70f), Offset(w * 0.64f, h * 0.70f), sw, StrokeCap.Round)
            }

            GlassIcon.History, GlassIcon.Clock -> {
                drawCircle(tint, radius = w * 0.35f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.66f, h * 0.58f), sw, StrokeCap.Round)
            }
        }
    }
}
