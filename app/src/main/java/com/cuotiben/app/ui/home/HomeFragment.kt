package com.cuotiben.app.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.databinding.FragmentHomeBinding
import com.cuotiben.app.ui.camera.CameraActivity
import com.cuotiben.app.review.DateUtils
import com.cuotiben.app.ui.review.ReviewActivity
import kotlinx.coroutines.launch

/** 首页：今日待复习数、错题总数、掌握度、拍照与复习入口 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = requireNotNull(_binding)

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
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        viewLifecycleOwner.lifecycleScope.launch {
            val app = requireActivity().application as App
            val today = DateUtils.startOfToday()
            val due = app.questionRepository.dueCount(today)
            val total = app.questionRepository.totalCount()
            val mastered = app.questionRepository.masteredCount()

            binding.tvDueCount.text = due.toString()
            binding.tvTotalCount.text = total.toString()
            binding.tvMasteryCount.text = getString(R.string.home_mastery_format, mastered, total)
            binding.progressMastery.progress = if (total == 0) 0 else mastered * 100 / total
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
