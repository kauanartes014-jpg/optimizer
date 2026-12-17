package com.optimizerpro.ff

import android.content.Context
import com.google.android.material.switchmaterial.SwitchMaterial

/** Preferências do usuário, salvas localmente no aparelho. */
class Prefs(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("optimizer_prefs", Context.MODE_PRIVATE)

    /** Pedir ao Android que encerre processos de apps de terceiros em segundo plano. */
    var killBackground: Boolean
        get() = sp.getBoolean(KEY_KILL, true)
        set(value) { sp.edit().putBoolean(KEY_KILL, value).apply() }

    /** Limpar o cache do próprio OPTIMIZER PRO FF. */
    var cleanCache: Boolean
        get() = sp.getBoolean(KEY_CACHE, true)
        set(value) { sp.edit().putBoolean(KEY_CACHE, value).apply() }

    /** Abrir o Free Fire automaticamente quando a otimização terminar. */
    var autoLaunch: Boolean
        get() = sp.getBoolean(KEY_AUTO, false)
        set(value) { sp.edit().putBoolean(KEY_AUTO, value).apply() }

    private companion object {
        const val KEY_KILL = "kill_bg"
        const val KEY_CACHE = "clean_cache"
        const val KEY_AUTO = "auto_launch"
    }
}

/** Liga um switch a uma preferência (lê o valor atual e grava ao alternar). */
fun SwitchMaterial.bindPref(get: () -> Boolean, set: (Boolean) -> Unit) {
    setOnCheckedChangeListener(null)
    isChecked = get()
    setOnCheckedChangeListener { _, checked -> set(checked) }
}
