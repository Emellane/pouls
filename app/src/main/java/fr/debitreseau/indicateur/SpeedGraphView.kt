package fr.debitreseau.indicateur

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator

/**
 * Mini-graphe « sparkline » des derniers débits de l'aperçu :
 * descendant en cyan, montant en orange, avec un dégradé très discret sous chaque courbe.
 *
 * Finitions visuelles :
 *  - courbes lissées (segments cubiques à tangente horizontale aux points, sans dépassement) ;
 *  - trois lignes de repère horizontales discrètes (25 / 50 / 75 %) et ligne de base ;
 *  - point lumineux à l'extrémité de chaque courbe (valeur la plus récente) ;
 *  - échelle qui monte immédiatement en cas de pic puis redescend progressivement, pour
 *    éviter les sauts brusques du tracé quand un pic isolé disparaît de la fenêtre.
 *
 * Alimenté uniquement par l'écran de l'application tant qu'il est visible (aucun coût
 * lorsque l'application est en arrière-plan). Les valeurs sont exprimées en octets/s.
 * Aucune allocation dans [onDraw] : les peintures, dégradés et chemins sont réutilisés.
 */
class SpeedGraphView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val buffer = GraphBuffer()

    /** Avancement du tracé (0 = rien, 1 = courbe entière) pour la révélation de gauche à droite. */
    private var reveal = 1f
    private var revealAnimator: ValueAnimator? = null

    private val density = resources.displayMetrics.density
    private val downColor = context.getColor(R.color.down)
    private val upColor = context.getColor(R.color.up)

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.divider)
        strokeWidth = density
        style = Paint.Style.STROKE
    }
    private val baselinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.card_stroke)
        strokeWidth = density
        style = Paint.Style.STROKE
    }
    private val downLinePaint = linePaint(downColor)
    private val upLinePaint = linePaint(upColor)
    private val downFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val upFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val dotHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val linePath = Path()
    private val fillPath = Path()

    private fun linePaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        strokeWidth = 2.0f * density
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val top = 3f * density
        val bottom = h - 2f * density
        downFillPaint.shader = gradient(downColor, top, bottom)
        upFillPaint.shader = gradient(upColor, top, bottom)
    }

    private fun gradient(color: Int, top: Float, bottom: Float): LinearGradient {
        val rgb = color and 0x00FFFFFF
        return LinearGradient(
            0f, top, 0f, bottom,
            rgb or 0x52000000, // ~32 % d'opacité en haut de la courbe
            rgb, // transparent vers le bas
            Shader.TileMode.CLAMP,
        )
    }

    /** Ajoute un point (débits en octets par seconde) et redessine. */
    fun addSample(downBytesPerSecond: Double, upBytesPerSecond: Double) {
        buffer.add(downBytesPerSecond, upBytesPerSecond)
        invalidate()
    }

    /**
     * Rejoue le tracé de la courbe de gauche à droite (au démarrage de l'aperçu).
     * Sans animations système ou hors fenêtre, la courbe s'affiche directement en entier.
     */
    fun playReveal() {
        revealAnimator?.cancel()
        revealAnimator = null
        if (!isAttachedToWindow || !ValueAnimator.areAnimatorsEnabled()) {
            reveal = 1f
            invalidate()
            return
        }
        reveal = 0f
        invalidate()
        val animator = ValueAnimator.ofFloat(0f, 1f)
        animator.duration = 650L
        animator.interpolator = DecelerateInterpolator()
        animator.addUpdateListener { animation ->
            reveal = animation.animatedFraction
            invalidate()
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                reveal = 1f
                invalidate()
            }

            override fun onAnimationCancel(animation: Animator) {
                reveal = 1f
            }
        })
        revealAnimator = animator
        animator.start()
    }

    override fun onDetachedFromWindow() {
        revealAnimator?.cancel()
        revealAnimator = null
        super.onDetachedFromWindow()
    }

    /** Efface l'historique (au démarrage de l'aperçu ou changement d'écran). */
    fun clear() {
        buffer.clear()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // Marge horizontale pour que le point de tête (et son halo) ne soit pas rogné.
        val inset = 3f * density
        val left = inset
        val right = w - inset
        val top = 3f * density
        val bottom = h - 2f * density

        // Lignes de repère discrètes (25 / 50 / 75 %) et ligne de base.
        val span = bottom - top
        canvas.drawLine(left, bottom - span * 0.25f, right, bottom - span * 0.25f, gridPaint)
        canvas.drawLine(left, bottom - span * 0.50f, right, bottom - span * 0.50f, gridPaint)
        canvas.drawLine(left, bottom - span * 0.75f, right, bottom - span * 0.75f, gridPaint)
        canvas.drawLine(left, bottom, right, bottom, baselinePaint)

        if (buffer.size < 2) return

        val stepX = (right - left) / (buffer.capacity - 1).toFloat()
        val startX = right - (buffer.size - 1) * stepX

        if (reveal < 1f) {
            // Révélation gauche → droite : on rogne le tracé sans allouer de Paint ni de Path.
            // La marge à droite évite de couper le halo du point de tête.
            val clipRight = startX + (right + 10f * density - startX) * reveal
            val save = canvas.save()
            canvas.clipRect(0f, 0f, clipRight, h)
            drawSeriesPair(canvas, startX, stepX, top, bottom)
            canvas.restoreToCount(save)
        } else {
            drawSeriesPair(canvas, startX, stepX, top, bottom)
        }
    }

    private fun drawSeriesPair(canvas: Canvas, startX: Float, stepX: Float, top: Float, bottom: Float) {
        drawSeries(canvas, up = false, downColor, startX, stepX, top, bottom, downLinePaint, downFillPaint)
        drawSeries(canvas, up = true, upColor, startX, stepX, top, bottom, upLinePaint, upFillPaint)
    }

    private fun drawSeries(
        canvas: Canvas,
        up: Boolean,
        color: Int,
        startX: Float,
        stepX: Float,
        top: Float,
        bottom: Float,
        linePaint: Paint,
        fillPaint: Paint,
    ) {
        linePath.reset()
        fillPath.reset()
        var prevX = 0f
        var prevY = 0f
        var lastX = startX
        var lastY = bottom
        for (i in 0 until buffer.size) {
            val x = startX + i * stepX
            val value = if (up) buffer.upAt(i) else buffer.downAt(i)
            val ratio = (value / buffer.scaleMax).coerceIn(0f, 1f)
            val y = bottom - ratio * (bottom - top)
            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, bottom)
                fillPath.lineTo(x, y)
            } else {
                // Courbe lissée : tangente horizontale au point courant (mi-abscisse commune
                // aux deux points de contrôle), ce qui évite les dépassements au-dessus du pic.
                val midX = (prevX + x) * 0.5f
                linePath.cubicTo(midX, prevY, midX, y, x, y)
                fillPath.cubicTo(midX, prevY, midX, y, x, y)
            }
            prevX = x
            prevY = y
            lastX = x
            lastY = y
        }
        fillPath.lineTo(lastX, bottom)
        fillPath.close()

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)

        // Point lumineux sur la valeur la plus récente.
        dotHaloPaint.color = color
        dotHaloPaint.alpha = 56
        dotPaint.color = color
        canvas.drawCircle(lastX, lastY, 5.5f * density, dotHaloPaint)
        canvas.drawCircle(lastX, lastY, 2.4f * density, dotPaint)
    }
}
