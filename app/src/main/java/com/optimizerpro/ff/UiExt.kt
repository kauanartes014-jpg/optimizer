package com.optimizerpro.ff

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.Toast

/** Pulso suave e infinito (usado no botão JOGAR FREE FIRE). Cancele em onDestroyView. */
fun View.pulse(): ObjectAnimator =
    ObjectAnimator.ofPropertyValuesHolder(
        this,
        PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.03f),
        PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.03f)
    ).apply {
        duration = 900
        repeatCount = ObjectAnimator.INFINITE
        repeatMode = ObjectAnimator.REVERSE
        interpolator = AccelerateDecelerateInterpolator()
        start()
    }

/** Efeito de "apertar" ao tocar. Não consome o toque, então o clique continua funcionando. */
@SuppressLint("ClickableViewAccessibility")
fun View.pressEffect() {
    setOnTouchListener { v, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                v.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
        }
        false
    }
}

/** Entrada suave: sobe e aparece. */
fun View.fadeInUp(delayMs: Long = 0) {
    alpha = 0f
    translationY = 48f
    animate().alpha(1f).translationY(0f)
        .setStartDelay(delayMs).setDuration(420)
        .setInterpolator(DecelerateInterpolator()).start()
}

/** Abre uma tela de configurações do Android; avisa se o aparelho não tiver essa tela. */
fun Context.openSystemSettings(action: String) {
    try {
        startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, R.string.settings_unavailable, Toast.LENGTH_SHORT).show()
    }
}
