package com.cuotiben.app.ui.list

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.data.Question
import com.cuotiben.app.databinding.FragmentListBinding
import com.cuotiben.app.ocr.ImageStorage
import com.cuotiben.app.ui.QuestionAdapter
import com.cuotiben.app.ui.detail.QuestionDetailActivity
import kotlinx.coroutines.launch

/** 错题列表页：搜索、按科目/知识点筛选、长按删除 */
class ListFragment : Fragment() {

    private var _binding: FragmentListBinding? = null
    private val binding get() = requireNotNull(_binding)

    private val viewModel: ListViewModel by viewModels {
        ListViewModel.factory((requireActivity().application as App).questionRepository)
    }

    private lateinit var adapter: QuestionAdapter
    private var subjectOptions = listOf<String>()
    private var knowledgePointOptions = listOf<String>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = QuestionAdapter(
            onItemClick = { q ->
                startActivity(
                    Intent(requireContext(), QuestionDetailActivity::class.java)
                        .putExtra(QuestionDetailActivity.EXTRA_QUESTION_ID, q.id)
                )
            },
            onItemLongClick = { q -> confirmDelete(q) }
        )
        binding.rvQuestionList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvQuestionList.adapter = adapter

        binding.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) =
                viewModel.setKeyword(s?.toString().orEmpty())

            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })

        binding.spinnerSubject.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val allLabel = getString(R.string.list_all_subjects)
                viewModel.setSubject(subjectOptions.getOrNull(position)?.takeUnless { it == allLabel })
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        binding.spinnerKnowledgePoint.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val allLabel = getString(R.string.list_all_knowledge_points)
                    viewModel.setKnowledgePoint(
                        knowledgePointOptions.getOrNull(position)?.takeUnless { it == allLabel }
                    )
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: ListUiState) {
        val allSubjects = getString(R.string.list_all_subjects)
        val allKps = getString(R.string.list_all_knowledge_points)
        updateSpinner(
            binding.spinnerSubject,
            listOf(allSubjects) + state.subjects,
            state.subject
        )
        updateSpinner(
            binding.spinnerKnowledgePoint,
            listOf(allKps) + state.knowledgePoints,
            state.knowledgePoint
        )
        adapter.setItems(state.questions)
        binding.tvEmpty.visibility = if (state.questions.isEmpty()) View.VISIBLE else View.GONE
        binding.rvQuestionList.visibility = if (state.questions.isEmpty()) View.GONE else View.VISIBLE
    }

    /** 仅在候选列表变化时重建下拉选项（避免输入搜索词时反复重建导致弹层闪动），并保持当前选中值 */
    private fun updateSpinner(spinner: Spinner, options: List<String>, selectedValue: String?) {
        val cached = if (spinner === binding.spinnerSubject) subjectOptions else knowledgePointOptions
        if (cached != options) {
            if (spinner === binding.spinnerSubject) subjectOptions = options else knowledgePointOptions = options
            spinner.adapter = makeAdapter(options)
        }
        val target = options.indexOf(selectedValue).coerceAtLeast(0)
        if (spinner.selectedItemPosition != target) spinner.setSelection(target)
    }

    private fun makeAdapter(items: List<String>): ArrayAdapter<String> =
        ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, items).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

    private fun confirmDelete(q: Question) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.delete_confirm_title)
            .setMessage(R.string.delete_confirm_message)
            .setPositiveButton(R.string.delete) { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val app = requireActivity().application as App
                    app.questionRepository.delete(q)
                    ImageStorage.delete(q.imagePath)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
