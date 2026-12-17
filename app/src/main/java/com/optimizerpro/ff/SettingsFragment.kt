package com.optimizerpro.ff

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.optimizerpro.ff.databinding.FragmentSettingsBinding

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ctx = requireContext()
        val prefs = Prefs(ctx)

        binding.swKill.bindPref({ prefs.killBackground }, { prefs.killBackground = it })
        binding.swCache.bindPref({ prefs.cleanCache }, { prefs.cleanCache = it })
        binding.swAuto.bindPref({ prefs.autoLaunch }, { prefs.autoLaunch = it })

        binding.btnAppInfo.pressEffect()
        binding.btnAppInfo.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${ctx.packageName}")
            )
            startActivity(intent)
        }

        @Suppress("DEPRECATION")
        val version = ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
        binding.tvVersion.text = "OPTIMIZER PRO FF v$version"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
