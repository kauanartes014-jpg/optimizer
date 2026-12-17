package com.optimizerpro.ff

import android.animation.ObjectAnimator
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.optimizerpro.ff.databinding.FragmentGameModeBinding

/** Modo Gamer: acesso rápido ao jogo, opções seguras e atalhos oficiais do sistema (sem root). */
class GameModeFragment : Fragment() {

    private var _binding: FragmentGameModeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: OptimizerViewModel by activityViewModels()
    private var pulseAnim: ObjectAnimator? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentGameModeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ctx = requireContext()
        val prefs = Prefs(ctx)

        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }

        binding.btnPlay.pressEffect()
        binding.btnOptimizeAndPlay.pressEffect()
        binding.btnPlay.setOnClickListener { GameLauncher.launch(requireActivity()) }
        binding.btnOptimizeAndPlay.setOnClickListener {
            // Otimiza e, ao terminar, a MainActivity abre o Free Fire.
            viewModel.start(launchAfter = true)
            (requireActivity() as MainActivity).navigateTo(R.id.nav_optimize)
        }
        pulseAnim = binding.btnPlay.pulse()

        binding.swKill.bindPref({ prefs.killBackground }, { prefs.killBackground = it })
        binding.swCache.bindPref({ prefs.cleanCache }, { prefs.cleanCache = it })
        binding.swAuto.bindPref({ prefs.autoLaunch }, { prefs.autoLaunch = it })

        binding.btnDnd.setOnClickListener {
            ctx.openSystemSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        }
        binding.btnBatterySaver.setOnClickListener {
            ctx.openSystemSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS)
        }
        binding.btnDisplay.setOnClickListener {
            ctx.openSystemSettings(Settings.ACTION_DISPLAY_SETTINGS)
        }
    }

    override fun onResume() {
        super.onResume()
        binding.tvGameStatus.text = GameLauncher.statusText(requireContext())
    }

    override fun onDestroyView() {
        pulseAnim?.cancel()
        pulseAnim = null
        super.onDestroyView()
        _binding = null
    }
}
