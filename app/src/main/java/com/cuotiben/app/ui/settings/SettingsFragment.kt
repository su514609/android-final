package com.cuotiben.app.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cuotiben.app.App
import com.cuotiben.app.R
import com.cuotiben.app.ai.AiProvider
import com.cuotiben.app.data.Subject
import com.cuotiben.app.databinding.FragmentSettingsBinding
import com.cuotiben.app.databinding.ItemSubjectBinding
import com.cuotiben.app.export.ExportService
import com.cuotiben.app.review.Notifier
import com.cuotiben.app.review.ReminderScheduler
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 设置页：API Key、每日提醒时间、科目管理 */
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = requireNotNull(_binding)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val viewModel: SettingsViewModel by viewModels {
        SettingsViewModel.factory((requireActivity().application as App).questionRepository)
    }

    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            viewLifecycleOwner.lifecycleScope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        requireContext().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (content.isNullOrBlank()) {
                    Toast.makeText(requireContext(), R.string.import_read_failed, Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val app = requireActivity().application as App
                val count = ExportService.restoreFromJson(app.questionRepository, content)
                if (count < 0) {
                    Toast.makeText(requireContext(), R.string.import_failed, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), getString(R.string.import_done, count), Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val app = requireActivity().application as App
        val settings = app.settingsRepository

        binding.etApiKey.setText(settings.apiKey)

        val providerNames = resources.getStringArray(R.array.settings_provider_names)
        val providerAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, providerNames)
        providerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerProvider.adapter = providerAdapter
        binding.spinnerProvider.setSelection(AiProvider.fromPref(settings.provider).ordinal)
        binding.spinnerProvider.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selected = AiProvider.entries[position]
                if (selected.prefValue != settings.provider) {
                    settings.provider = selected.prefValue
                    Toast.makeText(requireContext(), R.string.settings_provider_saved, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        binding.btnSaveKey.setOnClickListener {
            settings.apiKey = binding.etApiKey.text?.toString()?.trim().orEmpty()
            Toast.makeText(requireContext(), R.string.settings_key_saved, Toast.LENGTH_SHORT).show()
        }

        binding.switchReminder.isChecked = settings.reminderEnabled
        binding.switchReminder.setOnCheckedChangeListener { _, checked ->
            settings.reminderEnabled = checked
            if (checked) {
                requestNotificationPermissionIfNeeded()
                ReminderScheduler.schedule(requireContext(), settings, replace = true)
            } else {
                ReminderScheduler.cancel(requireContext())
                Toast.makeText(requireContext(), R.string.settings_reminder_canceled, Toast.LENGTH_SHORT).show()
            }
        }
        updateReminderTimeText(settings.reminderHour, settings.reminderMinute)
        binding.btnSetTime.setOnClickListener {
            TimePickerDialog(
                requireContext(),
                { _, hour, minute ->
                    settings.reminderHour = hour
                    settings.reminderMinute = minute
                    updateReminderTimeText(hour, minute)
                    if (settings.reminderEnabled) {
                        ReminderScheduler.schedule(requireContext(), settings, replace = true)
                    }
                    Toast.makeText(requireContext(), R.string.settings_reminder_saved, Toast.LENGTH_SHORT).show()
                },
                settings.reminderHour,
                settings.reminderMinute,
                true
            ).show()
        }

        binding.btnTestNotification.setOnClickListener {
            if (Notifier.showTestNotification(requireContext())) {
                Toast.makeText(requireContext(), R.string.settings_notify_test_sent, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), R.string.settings_notify_permission_required, Toast.LENGTH_SHORT).show()
                requestNotificationPermissionIfNeeded()
            }
        }

        binding.btnAddSubject.setOnClickListener { showAddSubjectDialog() }

        binding.btnExportText.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                val file = ExportService.exportText(requireContext(), app.questionRepository)
                if (file == null) {
                    Toast.makeText(requireContext(), R.string.export_empty, Toast.LENGTH_SHORT).show()
                } else {
                    ExportService.shareFile(
                        requireContext(), file, "text/plain", getString(R.string.export_chooser_text)
                    )
                }
            }
        }
        binding.btnExportJson.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                val file = ExportService.exportJson(requireContext(), app.questionRepository)
                if (file == null) {
                    Toast.makeText(requireContext(), R.string.export_empty, Toast.LENGTH_SHORT).show()
                } else {
                    ExportService.shareFile(
                        requireContext(), file, "application/json", getString(R.string.export_chooser_json)
                    )
                }
            }
        }
        binding.btnImportJson.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.import_confirm_title)
                .setMessage(R.string.import_confirm_message)
                .setPositiveButton(R.string.import_confirm_ok) { _, _ ->
                    importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.subjects.collect { subjects -> renderSubjects(subjects) }
            }
        }
    }

    private fun renderSubjects(subjects: List<Subject>) {
        binding.llSubjectList.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())
        subjects.forEach { s ->
            val item = ItemSubjectBinding.inflate(inflater, binding.llSubjectList, false)
            item.tvSubjectName.text = s.name
            item.btnDeleteSubject.setOnClickListener { confirmDeleteSubject(s) }
            binding.llSubjectList.addView(item.root)
        }
        binding.tvSubjectEmpty.visibility = if (subjects.isEmpty()) View.VISIBLE else View.GONE
        binding.llSubjectList.visibility = if (subjects.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun confirmDeleteSubject(subject: Subject) {
        viewLifecycleOwner.lifecycleScope.launch {
            val app = requireActivity().application as App
            val count = app.questionRepository.countBySubject(subject.name)
            val message = if (count > 0) {
                getString(R.string.settings_subject_delete_with_count, subject.name, count)
            } else {
                getString(R.string.settings_subject_delete_confirm)
            }
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.delete)
                .setMessage(message)
                .setPositiveButton(R.string.delete) { _, _ ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        app.questionRepository.removeSubject(subject)
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    private fun showAddSubjectDialog() {
        val input = EditText(requireContext()).apply {
            hint = getString(R.string.settings_subject_hint)
            inputType = InputType.TYPE_CLASS_TEXT
        }
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.settings_add_subject)
            .setView(input)
            .setPositiveButton(R.string.add, null)
            .setNegativeButton(R.string.cancel, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = input.text.toString().trim()
                if (name.isBlank()) {
                    Toast.makeText(requireContext(), R.string.settings_subject_hint, Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    val app = requireActivity().application as App
                    val ok = app.questionRepository.addSubject(name)
                    if (ok) {
                        Toast.makeText(requireContext(), R.string.subject_added, Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                    } else {
                        Toast.makeText(requireContext(), R.string.subject_exists, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun updateReminderTimeText(hour: Int, minute: Int) {
        binding.tvReminderTime.text = String.format(Locale.CHINA, "%02d:%02d", hour, minute)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
