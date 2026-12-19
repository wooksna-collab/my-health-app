package com.wooksna.myhealth.ui.coach

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.wooksna.myhealth.coach.Exercise
import com.wooksna.myhealth.coach.P
import com.wooksna.myhealth.coach.Pose
import com.wooksna.myhealth.coach.Prop

private fun lerp(a: P, b: P, t: Float) = P(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun lerp(a: Pose, b: Pose, t: Float) = Pose(
    lerp(a.head, b.head, t), lerp(a.neck, b.neck, t), lerp(a.hip, b.hip, t),
    lerp(a.lElbow, b.lElbow, t), lerp(a.lHand, b.lHand, t), lerp(a.rElbow, b.rElbow, t), lerp(a.rHand, b.rHand, t),
    lerp(a.lKnee, b.lKnee, t), lerp(a.lFoot, b.lFoot, t), lerp(a.rKnee, b.rKnee, t), lerp(a.rFoot, b.rFoot, t),
)

/** 동작 그림: 막대 인형이 두 자세 사이를 천천히 오간다 */
@Composable
fun ExerciseFigure(exercise: Exercise, animate: Boolean, modifier: Modifier = Modifier) {
    val t = if (animate) {
        val transition = rememberInfiniteTransition(label = "figure")
        val v by transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(exercise.cycleMillis / 2, easing = if (exercise.cycleMillis > 4000) LinearEasing else FastOutSlowInEasing),
                RepeatMode.Reverse,
            ),
            label = "t",
        )
        v
    } else 0f
    val body = MaterialTheme.colorScheme.primary
    val propColor = MaterialTheme.colorScheme.outline
    Canvas(modifier) {
        val side = minOf(size.width, size.height)
        val ox = (size.width - side) / 2
        val oy = (size.height - side) / 2
        fun o(p: P) = Offset(ox + p.x * side, oy + p.y * side)
        val stroke = side * 0.035f

        // 바닥
        drawLine(propColor, o(P(0.05f, 0.92f)), o(P(0.95f, 0.92f)), strokeWidth = stroke * 0.4f)
        drawProp(exercise.prop, ::o, side, propColor, stroke)

        val pose = lerp(exercise.poseA, exercise.poseB, t)
        fun limb(a: P, b: P) = drawLine(body, o(a), o(b), strokeWidth = stroke, cap = StrokeCap.Round)
        limb(pose.neck, pose.hip)
        limb(pose.neck, pose.lElbow); limb(pose.lElbow, pose.lHand)
        limb(pose.neck, pose.rElbow); limb(pose.rElbow, pose.rHand)
        limb(pose.hip, pose.lKnee); limb(pose.lKnee, pose.lFoot)
        limb(pose.hip, pose.rKnee); limb(pose.rKnee, pose.rFoot)
        drawCircle(body, radius = side * 0.06f, center = o(pose.head))
    }
}

private fun DrawScope.drawProp(prop: Prop, o: (P) -> Offset, side: Float, color: androidx.compose.ui.graphics.Color, stroke: Float) {
    when (prop) {
        Prop.NONE -> Unit
        Prop.WALL -> drawLine(color, o(P(0.85f, 0.05f)), o(P(0.85f, 0.92f)), strokeWidth = stroke)
        Prop.MAT -> drawRect(color.copy(alpha = 0.25f), topLeft = o(P(0.05f, 0.905f)), size = Size(side * 0.9f, side * 0.02f))
        Prop.CHAIR -> {
            val s = Stroke(width = stroke * 0.6f)
            // 의자 (인형 뒤쪽)
            drawLine(color, o(P(0.22f, 0.66f)), o(P(0.40f, 0.66f)), strokeWidth = s.width)
            drawLine(color, o(P(0.22f, 0.40f)), o(P(0.22f, 0.92f)), strokeWidth = s.width)
            drawLine(color, o(P(0.40f, 0.66f)), o(P(0.40f, 0.92f)), strokeWidth = s.width)
        }
    }
}
