package com.cuotiben.app.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import androidx.appcompat.app.AlertDialog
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

/** 首页：今日待复习数、错题总数、掌握度、拍照与复习入口（复习范围可选） */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = requireNotNull(_binding)

    private val viewModel: HomeViewModel by viewModels {
        HomeViewModel.factory((requireActivity().application as App).questionRepository)
    }

    private var lastState = HomeUiState()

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
        binding.btnStartReview.setOnClickListener { showScopeDialog(lastState) }
        binding.cardTodayDue.setOnClickListener { startReview(ReviewActivity.Scope.DUE) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    lastState = state
                    render(state)
                }
            }
        }
    }

    private fun render(state: HomeUiState) {
        binding.tvDueCount.text = state.dueCount.toString()
        binding.tvTotalCount.text = state.total.toString()
        binding.tvMasteryCount.text = getString(R.string.home_mastery_format, state.mastered, state.total)
        binding.progressMastery.progress = if (state.total == 0) 0 else state.mastered * 100 / state.total
    }

    private fun showScopeDialog(state: HomeUiState) {
        val picker = layoutInflater.inflate(R.layout.dialog_review_scope, null)
        val rbDue = picker.findViewById<RadioButton>(R.id.rb_scope_due)
        val rbUnmastered = picker.findViewById<RadioButton>(R.id.rb_scope_unmastered)
        val rbRandom = picker.findViewById<RadioButton>(R.id.rb_scope_random)
        val spCount = picker.findViewById<Spinner>(R.id.sp_scope_count)
        val spSubject = picker.findViewById<Spinner>(R.id.sp_scope_subject)

        rbDue.text = getString(R.string.review_scope_due, state.dueCount)
        rbUnmastered.text = getString(R.string.review_scope_unmastered, state.total - state.mastered)

        val counts = listOf(5, 10, 20)
        spCount.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, counts).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spCount.setSelection(1)
        updateCountEnabled(picker, rbRandom.isChecked)
        picker.findViewById<RadioGroup>(R.id.rg_scope).setOnCheckedChangeListener { _, checkedId ->
            updateCountEnabled(picker, checkedId == R.id.rb_scope_random)
        }

        val subjectOptions = listOf(getString(R.string.list_all_subjects)) + state.subjects
        spSubject.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, subjectOptions).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.review_scope_title)
            .setView(picker)
            .setPositiveButton(R.string.review_scope_start) { _, _ ->
                val scope = when (picker.findViewById<RadioGroup>(R.id.rg_scope).checkedRadioButtonId) {
                    R.id.rb_scope_unmastered -> ReviewActivity.Scope.UNMASTERED
                    R.id.rb_scope_random -> ReviewActivity.Scope.RANDOM
                    else -> ReviewActivity.Scope.DUE
                }
                val subject = spSubject.selectedItemPosition.takeIf { it > 0 }?.let { state.subjects[it - 1] }
                startReview(scope, subject, counts[spCount.selectedItemPosition])
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun updateCountEnabled(picker: View, enabled: Boolean) {
        picker.findViewById<Spinner>(R.id.sp_scope_count).isEnabled = enabled
        picker.findViewById<Spinner>(R.id.sp_scope_count).alpha = if (enabled) 1f else 0.5f
        picker.findViewById<View>(R.id.tv_scope_count_label).alpha = if (enabled) 1f else 0.5f
    }

    private fun startReview(scope: ReviewActivity.Scope, subject: String? = null, limit: Int = 10) {
        startActivity(
            Intent(requireContext(), ReviewActivity::class.java)
                .putExtra(ReviewActivity.EXTRA_SCOPE, scope.name)
                .putExtra(ReviewActivity.EXTRA_SUBJECT, subject)
                .putExtra(ReviewActivity.EXTRA_LIMIT, limit)
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
