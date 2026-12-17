package com.cuotiben.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.cuotiben.app.R
import com.cuotiben.app.data.Question
import com.cuotiben.app.databinding.ItemQuestionBinding
import com.cuotiben.app.review.DateUtils

/** 错题列表适配器：单击查看详情，长按删除 */
class QuestionAdapter(
    private val onItemClick: (Question) -> Unit,
    private val onItemLongClick: (Question) -> Unit
) : RecyclerView.Adapter<QuestionAdapter.QuestionViewHolder>() {

    private val items = mutableListOf<Question>()

    fun setItems(list: List<Question>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QuestionViewHolder {
        val binding = ItemQuestionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return QuestionViewHolder(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: QuestionViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class QuestionViewHolder(private val binding: ItemQuestionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(q: Question) {
            binding.tvSubject.text = binding.root.context.getString(
                R.string.summary_item_format, q.subject, q.questionType
            )
            binding.tvQuestionText.text = q.ocrText
            binding.tvKnowledgePoints.text = q.knowledgePoints
            val today = DateUtils.startOfToday()
            binding.tvDueInfo.text = if (q.dueDate <= today) {
                binding.root.context.getString(R.string.due_today)
            } else {
                binding.root.context.getString(R.string.due_format, DateUtils.formatDate(q.dueDate))
            }
            binding.root.setOnClickListener { onItemClick(q) }
            binding.root.setOnLongClickListener {
                onItemLongClick(q)
                true
            }
        }
    }
}
