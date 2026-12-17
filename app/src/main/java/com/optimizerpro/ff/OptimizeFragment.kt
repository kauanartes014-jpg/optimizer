package com.optimizerpro.ff

import android.animation.ObjectAnimator
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.optimizerpro.ff.databinding.FragmentOptimizeBinding
import com.optimizerpro.ff.databinding.ItemResultBinding

class OptimizeFragment : Fragment() {

    private var _binding: FragmentOptimizeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: OptimizerViewModel by activityViewModels()

    private var spin: ObjectAnimator? = null
    private var pulseAnim: ObjectAnimator? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _binding = FragmentOptimizeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnStart.pressEffect()
        binding.btnPlay.pressEffect()
        binding.btnStart.setOnClickListener { viewModel.start() }
        binding.btnPlay.setOnClickListener { GameLauncher.launch(requireActivity()) }
        pulseAnim = binding.btnPlay.pulse()

        spin = ObjectAnimator.ofFloat(binding.ring, View.ROTATION, 0f, 360f).apply {
            duration = 1200
            repeatCount = ObjectAnimator.INFINITE
            interpolator = LinearInterpolator()
        }

        viewModel.state.observe(viewLifecycleOwner) { render(it) }
    }

    private fun render(state: OptState) {
        when (state) {
            is OptState.Idle -> {
                stopSpin()
                binding.tvPercent.text = getString(R.string.opt_idle)
                binding.tvPhase.text = getString(R.string.opt_idle_hint)
                binding.progressBar.setProgressCompat(0, false)
                binding.btnStart.isEnabled = true
                binding.btnStart.text = getString(R.string.btn_optimize)
                binding.resultsBlock.visibility = View.GONE
            }
            is OptState.Running -> {
                startSpin()
                binding.tvPercent.text = "${state.percent}%"
                binding.tvPhase.text = state.label
                binding.progressBar.setProgressCompat(state.percent, true)
                binding.btnStart.isEnabled = false
                binding.btnStart.text = getString(R.string.btn_optimizing)
                binding.resultsBlock.visibility = View.GONE
            }
            is OptState.Done -> {
                stopSpin()
                binding.tvPercent.text = "100%"
                binding.tvPhase.text = getString(R.string.opt_done)
                binding.progressBar.setProgressCompat(100, true)
                binding.btnStart.isEnabled = true
                binding.btnStart.text = getString(R.string.btn_optimize_again)
                showReport(state.report)
            }
        }
    }

    private fun showReport(report: OptimizationReport) {
        val list = binding.resultsList
        list.removeAllViews()
        for (item in report.items) {
            val row = ItemResultBinding.inflate(layoutInflater, list, false)
            row.tvTitle.text = item.title
            row.tvDetail.text = item.detail
            val (symbol, colorRes) = when (item.status) {
                Status.DONE -> "✓" to R.color.ok_green
                Status.WARN -> "!" to R.color.warn_amber
                Status.INFO -> "i" to R.color.info_gray
                Status.SKIPPED -> "–" to R.color.info_gray
            }
            row.tvIcon.text = symbol
            row.tvIcon.setTextColor(ContextCompat.getColor(requireContext(), colorRes))
            list.addView(row.root)
        }
        binding.tvDuration.text = "Tempo de execução: %.1f s".format(report.durationMs / 1000f)
        if (binding.resultsBlock.visibility != View.VISIBLE) {
            binding.resultsBlock.visibility = View.VISIBLE
            binding.resultsBlock.fadeInUp(0)
        }
    }

    private fun startSpin() {
        if (spin?.isRunning == true) return
        binding.ring.animate().alpha(1f).setDuration(250).start()
        spin?.start()
    }

    private fun stopSpin() {
        spin?.cancel()
        binding.ring.rotation = 0f
        binding.ring.animate().alpha(0.35f).setDuration(250).start()
    }

    override fun onDestroyView() {
        spin?.cancel()
        pulseAnim?.cancel()
        spin = null
        pulseAnim = null
        super.onDestroyView()
        _binding = null
    }
}
