package com.cuotiben.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.cuotiben.app.data.Subject
import com.cuotiben.app.databinding.ItemSubjectBinding

/** 科目列表适配器（设置页科目管理） */
class SubjectAdapter(
    private val onDelete: (Subject) -> Unit
) : RecyclerView.Adapter<SubjectAdapter.SubjectViewHolder>() {

    private val items = mutableListOf<Subject>()

    fun setItems(list: List<Subject>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SubjectViewHolder {
        val binding = ItemSubjectBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SubjectViewHolder(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: SubjectViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class SubjectViewHolder(private val binding: ItemSubjectBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(s: Subject) {
            binding.tvSubjectName.text = s.name
            binding.btnDeleteSubject.setOnClickListener { onDelete(s) }
        }
    }
}
