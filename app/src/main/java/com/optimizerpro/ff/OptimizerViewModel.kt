package com.optimizerpro.ff

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

sealed interface OptState {
    object Idle : OptState
    data class Running(val percent: Int, val label: String) : OptState
    data class Done(val report: OptimizationReport) : OptState
}

/** Estado da otimização, compartilhado entre as telas (sobrevive a rotação de tela). */
class OptimizerViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableLiveData<OptState>(OptState.Idle)
    val state: LiveData<OptState> = _state

    private var pendingLaunch = false

    fun isRunning() = _state.value is OptState.Running

    /** Retorna true uma única vez se o jogo deve abrir quando a otimização terminar. */
    fun consumePendingLaunch(): Boolean {
        val v = pendingLaunch
        pendingLaunch = false
        return v
    }

    fun start(launchAfter: Boolean = false) {
        if (isRunning()) return
        val prefs = Prefs(getApplication())
        pendingLaunch = launchAfter || prefs.autoLaunch
        val options = OptimizerOptions(prefs.killBackground, prefs.cleanCache)

        _state.value = OptState.Running(0, "Iniciando…")
        viewModelScope.launch {
            val report = Optimizer.run(getApplication(), options) { percent, label ->
                _state.value = OptState.Running(percent, label)
            }
            _state.value = OptState.Done(report)
        }
    }
}
