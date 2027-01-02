package com.mahyay.shared.ui

import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos

/**
 * التنقل كالمصحف المطبوع: الصفحة الفردية يمين والزوجية يسارها.
 * من اليمنى إلى اليسرى: الصفحتان متجاورتان وبينهما ثنية الكعب، فتنتقل العين بينهما.
 * من اليسرى إلى اليمنى التالية: الورقة تُقلَب من طرفها الأيسر حول الكعب، وتحتها الصفحة الجديدة ثابتة.
 * والرجوع عكس ذلك بالضبط.
 */
internal object PageTurn {
    /** صفحة يسرى (رقمها زوجي): ما بعدها ورقة جديدة. */
    fun isLeft(index: Int): Boolean = (index + 1) % 2 == 0

    /** زاوية ورقة [index] وقد تجاوزها الموضع بـ [passed] (من 0 إلى 1)، أو 0 إن كانت لا تُقلَب. طرفها يتبع الإصبع: عرضها الظاهر 1 - [passed]. */
    fun angle(index: Int, passed: Float): Float =
        if (isLeft(index) && passed > 0f) (acos(1f - passed.coerceAtMost(1f)) * 180f / PI.toFloat()) else 0f

    /** الصفحة ثابتة مكانها لأن ورقة تُقلَب: إما هي الورقة، أو هي التي تحتها. */
    fun pinned(index: Int, passed: Float): Boolean =
        (isLeft(index) && passed > 0f && passed < 1f) || (!isLeft(index) && passed < 0f && passed > -1f && index > 0)
}

/** الواجهة RTL دائماً: الصفحة التالية يسار الحالية. */
internal fun Modifier.pageTurn(state: PagerState, index: Int, paper: Color): Modifier {
    fun passed() = state.currentPage - index + state.currentPageOffsetFraction
    return zIndex(if (PageTurn.isLeft(index)) 1f else 0f)
        .graphicsLayer {
            val p = passed()
            if (!PageTurn.pinned(index, p)) return@graphicsLayer
            // المقلّب يزيح الصفحة بمقدار p نحو اليمين (RTL)؛ نلغي الإزاحة فتبقى مكانها.
            translationX = -p * size.width
            val angle = PageTurn.angle(index, p)
            if (angle > 0f) {
                transformOrigin = TransformOrigin(1f, 0.5f)
                cameraDistance = 48f * density
                rotationY = angle
            }
        }
        .drawWithContent {
            val p = passed()
            val moving = abs(p) > 0.001f && abs(p) < 1f
            // خلفية الورقة معتمة، فلا يظهر ما تحتها من خلالها.
            if (moving) drawRect(paper)
            drawContent()
            if (!moving) return@drawWithContent
            val fold = size.width * 0.09f
            when {
                // الورقة وهي تُقلَب: يزيد ظلها كلما ارتفعت.
                PageTurn.angle(index, p) > 0f -> drawRect(Color.Black.copy(alpha = 0.28f * p))
                // الصفحة الجديدة تحتها: ظل الورقة ينحسر عنها.
                PageTurn.pinned(index, p) -> drawRect(Color.Black.copy(alpha = 0.22f * -p))
                // متجاورتان: ظل الثنية عند الكعب، يسار اليمنى ويمين اليسرى.
                PageTurn.isLeft(index) -> drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f)), size.width - fold, size.width),
                    Offset(size.width - fold, 0f), Size(fold, size.height),
                )
                else -> drawRect(
                    Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent), 0f, fold),
                    Offset.Zero, Size(fold, size.height),
                )
            }
        }
}
