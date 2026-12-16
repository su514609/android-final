package com.cuotiben.app.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.databinding.FragmentHomeBinding
import com.cuotiben.app.ui.camera.CameraActivity
import com.cuotiben.app.ui.review.ReviewActivity
import kotlinx.coroutines.launch

/** 首页：今日待复习数、错题总数、掌握度、拍照与复习入口 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = requireNotNull(_binding)

    private val viewModel: HomeViewModel by viewModels {
        HomeViewModel.factory((requireActivity().application as App).questionRepository)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnTakePhoto.setOnClickListener {
            startActivity(Intent(requireContext(), CameraActivity::class.java))
        }
        binding.btnStartReview.setOnClickListener {
            startActivity(Intent(requireContext(), ReviewActivity::class.java))
        }
        binding.cardTodayDue.setOnClickListener {
            startActivity(Intent(requireContext(), ReviewActivity::class.java))
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: HomeUiState) {
        binding.tvDueCount.text = state.dueCount.toString()
        binding.tvTotalCount.text = state.total.toString()
        binding.tvMasteryCount.text = getString(R.string.home_mastery_format, state.mastered, state.total)
        binding.progressMastery.progress = if (state.total == 0) 0 else state.mastered * 100 / state.total
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
