package com.optimizerpro.ff

import android.animation.ObjectAnimator
import android.os.Bundle
import android.text.format.Formatter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.optimizerpro.ff.databinding.FragmentHomeBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: OptimizerViewModel by activityViewModels()
    private var pulseAnim: ObjectAnimator? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnOptimize.pressEffect()
        binding.btnPlay.pressEffect()

        binding.btnOptimize.setOnClickListener {
            viewModel.start()
            (requireActivity() as MainActivity).navigateTo(R.id.nav_optimize)
        }
        binding.btnPlay.setOnClickListener { GameLauncher.launch(requireActivity()) }
        binding.cardGameMode.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                    android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.container, GameModeFragment())
                .addToBackStack("game_mode")
                .commit()
        }

        pulseAnim = binding.btnPlay.pulse()

        if (savedInstanceState == null) {
            binding.headerBlock.fadeInUp(0)
            binding.cardMonitor.fadeInUp(80)
            binding.btnOptimize.fadeInUp(160)
            binding.cardGameMode.fadeInUp(240)
        }

        // Atualiza as informações reais a cada 2 s enquanto a tela está visível.
        val appContext = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    val stats = withContext(Dispatchers.Default) { DeviceMonitor.read(appContext) }
                    if (_binding != null) render(stats)
                    delay(2000)
                }
            }
        }
    }

    private fun render(s: DeviceStats) {
        val ctx = requireContext()
        fun fmt(v: Long) = Formatter.formatShortFileSize(ctx, v)

        binding.tvRamValue.text =
            "${fmt(s.ramAvailable)} livres de ${fmt(s.ramTotal)} (${s.ramUsedPercent}% em uso)" +
                if (s.lowMemory) " · memória baixa" else ""
        binding.pbRam.setProgressCompat(s.ramUsedPercent, true)

        binding.tvStorageValue.text =
            "${fmt(s.storageFree)} livres de ${fmt(s.storageTotal)} (${s.storageUsedPercent}% em uso)"
        binding.pbStorage.setProgressCompat(s.storageUsedPercent, true)

        if (s.batteryPercent >= 0) {
            val temp = if (s.batteryTempC.isNaN()) "" else " · %.1f °C".format(s.batteryTempC)
            val chg = if (s.charging) " · carregando" else ""
            binding.tvBatteryValue.text = "${s.batteryPercent}%$temp$chg"
            binding.pbBattery.setProgressCompat(s.batteryPercent, true)
        } else {
            binding.tvBatteryValue.text = "indisponível"
            binding.pbBattery.setProgressCompat(0, false)
        }

        binding.tvDevice.text =
            "${s.manufacturer.replaceFirstChar { it.uppercase() }} ${s.model}\n" +
                "Android ${s.androidRelease} (API ${s.sdk}) · ${s.cpuCores} núcleos · ${s.abi}"

        binding.tvGameStatus.text = GameLauncher.statusText(ctx)
    }

    override fun onDestroyView() {
        pulseAnim?.cancel()
        pulseAnim = null
        super.onDestroyView()
        _binding = null
    }
}
