package com.cuotiben.app.ui.list

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.databinding.FragmentListBinding
import com.cuotiben.app.ocr.ImageStorage
import com.cuotiben.app.ui.QuestionAdapter
import com.cuotiben.app.ui.detail.QuestionDetailActivity
import kotlinx.coroutines.launch

/** 错题列表页：搜索、按科目/知识点筛选、长按删除 */
class ListFragment : Fragment() {

    private var _binding: FragmentListBinding? = null
    private val binding get() = requireNotNull(_binding)

    private lateinit var adapter: QuestionAdapter
    private var subjectOptions = mutableListOf<String>()
    private var knowledgePointOptions = mutableListOf<String>()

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
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = loadData()
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })

        val subjectListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) =
                loadData()

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        binding.spinnerSubject.onItemSelectedListener = subjectListener
        binding.spinnerKnowledgePoint.onItemSelectedListener = subjectListener
    }

    override fun onResume() {
        super.onResume()
        loadFilters()
        loadData()
    }

    private fun loadFilters() {
        viewLifecycleOwner.lifecycleScope.launch {
            val app = requireActivity().application as App
            val subjects = app.questionRepository.allSubjects().map { it.name }
            val kps = app.questionRepository.distinctKnowledgePoints()
            subjectOptions = mutableListOf(getString(R.string.list_all_subjects)).apply { addAll(subjects) }
            knowledgePointOptions = mutableListOf(getString(R.string.list_all_knowledge_points)).apply { addAll(kps) }
            binding.spinnerSubject.adapter = makeAdapter(subjectOptions)
            binding.spinnerKnowledgePoint.adapter = makeAdapter(knowledgePointOptions)
        }
    }

    private fun makeAdapter(items: List<String>): ArrayAdapter<String> =
        ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, items).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

    private fun loadData() {
        viewLifecycleOwner.lifecycleScope.launch {
            val app = requireActivity().application as App
            val keyword = binding.etSearch.text?.toString().orEmpty()
            val subject = subjectOptions.getOrNull(binding.spinnerSubject.selectedItemPosition)
                ?.takeUnless { it == getString(R.string.list_all_subjects) }
            val knowledgePoint = knowledgePointOptions.getOrNull(binding.spinnerKnowledgePoint.selectedItemPosition)
                ?.takeUnless { it == getString(R.string.list_all_knowledge_points) }
            val result = app.questionRepository.query(keyword, subject, knowledgePoint)
            adapter.setItems(result)
            binding.tvEmpty.visibility = if (result.isEmpty()) View.VISIBLE else View.GONE
            binding.rvQuestionList.visibility = if (result.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun confirmDelete(q: com.cuotiben.app.data.Question) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.delete_confirm_title)
            .setMessage(R.string.delete_confirm_message)
            .setPositiveButton(R.string.delete) { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val app = requireActivity().application as App
                    app.questionRepository.delete(q)
                    ImageStorage.delete(q.imagePath)
                    loadFilters()
                    loadData()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
