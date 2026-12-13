package com.roomify.app.ui.student

import android.content.res.ColorStateList
import android.view.View
import android.widget.ArrayAdapter
import android.widget.RadioButton
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.roomify.app.R
import com.roomify.app.data.remote.common.ApiResult
import com.roomify.app.data.remote.dto.catalog.UniversityResponse
import com.roomify.app.data.repository.CatalogRepository
import com.roomify.app.databinding.ViewStudentRoomSortSheetBinding
import com.roomify.app.ui.common.feedback.TitaniumFeedbackHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Bottom Sheet riêng của Student; chỉ áp dụng tiêu chí khi người dùng xác nhận. */
class StudentRoomSortSheet(
    private val activity: AppCompatActivity,
    private val catalogRepository: CatalogRepository,
    private val currentSort: StudentRoomSort,
    private val currentUniversityId: Long?,
    private val onApply: (StudentRoomSort, UniversityResponse?) -> Unit
) {
    private val dialog = BottomSheetDialog(activity)
    private val binding = ViewStudentRoomSortSheetBinding.inflate(activity.layoutInflater)
    private var selectedSort = currentSort
    private var universities = emptyList<UniversityResponse>()
    private var loadJob: Job? = null
    private var loaded = false
    private var submitted = false
    private val optionIds = mutableMapOf<Int, StudentRoomSort>()

    fun show() {
        if (activity.isFinishing || activity.isDestroyed) return
        dialog.setContentView(binding.root)
        setupOptions()
        binding.btnSortCancel.setOnClickListener { dismiss() }
        binding.btnSortRetry.setOnClickListener { loadUniversities() }
        binding.btnSortApply.setOnClickListener { applySelection() }
        dialog.setOnDismissListener {
            loadJob?.cancel()
            loadJob = null
        }
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.show()
        updateDistancePanel()
    }

    private fun setupOptions() {
        val tint = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(
                ContextCompat.getColor(activity, R.color.student_primary),
                ContextCompat.getColor(activity, R.color.student_secondary)
            )
        )
        for (sort in StudentRoomSort.values()) {
            val option = RadioButton(activity).apply {
                id = View.generateViewId()
                setText(sort.label)
                setTextColor(tint)
                buttonTintList = tint
                textSize = 15f
                typeface = ResourcesCompat.getFont(activity, R.font.student_be_vietnam_semibold)
                minHeight = (48 * resources.displayMetrics.density).toInt()
            }
            optionIds[option.id] = sort
            binding.sortOptions.addView(option)
            if (sort == currentSort) binding.sortOptions.check(option.id)
        }
        binding.sortOptions.setOnCheckedChangeListener { _, checkedId ->
            selectedSort = optionIds[checkedId] ?: return@setOnCheckedChangeListener
            updateDistancePanel()
        }
    }

    private fun updateDistancePanel() {
        val distance = selectedSort == StudentRoomSort.DISTANCE
        binding.distancePanel.isVisible = distance
        binding.btnSortApply.isEnabled = !distance || (loaded && universities.isNotEmpty())
        if (distance && !loaded && loadJob?.isActive != true) loadUniversities()
    }

    private fun loadUniversities() {
        loadJob?.cancel()
        loaded = false
        binding.sortUniversityProgress.isVisible = true
        binding.sortUniversitySpinner.isVisible = false
        binding.btnSortRetry.isVisible = false
        binding.tvSortUniversityError.isVisible = false
        binding.btnSortApply.isEnabled = selectedSort != StudentRoomSort.DISTANCE
        loadJob = activity.lifecycleScope.launch {
            try {
                when (val result = catalogRepository.getUniversities()) {
                    is ApiResult.Success -> {
                        universities = result.data.orEmpty().filter { it.universityId > 0 }.distinctBy { it.universityId }
                        if (universities.isEmpty()) {
                            showLoadError(activity.getString(R.string.student_sort_no_university))
                        } else {
                            bindUniversities()
                        }
                    }
                    is ApiResult.Error -> showLoadError(activity.getString(R.string.student_sort_university_error))
                    ApiResult.Loading -> showLoadError(activity.getString(R.string.student_sort_university_error))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                showLoadError(activity.getString(R.string.student_sort_university_error))
            } finally {
                binding.sortUniversityProgress.isVisible = false
                binding.btnSortApply.isEnabled = selectedSort != StudentRoomSort.DISTANCE ||
                    (loaded && universities.isNotEmpty())
            }
        }
    }

    private fun bindUniversities() {
        loaded = true
        val labels = listOf(activity.getString(R.string.student_sort_choose_university)) +
            universities.map { it.universityName }
        binding.sortUniversitySpinner.adapter = ArrayAdapter(
            dialog.context, android.R.layout.simple_spinner_item, labels
        ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        val previousIndex = universities.indexOfFirst { it.universityId == currentUniversityId }
        binding.sortUniversitySpinner.setSelection(previousIndex + 1)
        binding.sortUniversitySpinner.isVisible = true
    }

    private fun showLoadError(message: String) {
        binding.tvSortUniversityError.text = message
        binding.tvSortUniversityError.isVisible = true
        binding.btnSortRetry.isVisible = true
    }

    private fun applySelection() {
        if (submitted) return
        val university = if (selectedSort == StudentRoomSort.DISTANCE) {
            universities.getOrNull(binding.sortUniversitySpinner.selectedItemPosition - 1)
        } else null
        if (selectedSort == StudentRoomSort.DISTANCE && university == null) {
            binding.tvSortUniversityError.setText(R.string.student_sort_choose_university)
            binding.tvSortUniversityError.isVisible = true
            return
        }
        submitted = true
        val changed = currentSort != selectedSort || currentUniversityId != university?.universityId
        dismiss()
        if (changed) {
            onApply(selectedSort, university)
            // Chỉ xác nhận tiêu chí đã chọn, không báo tải dữ liệu thành công trước API.
            TitaniumFeedbackHelper.info(activity, activity.getString(R.string.student_sort_applied, activity.getString(selectedSort.label)))
        }
    }

    fun dismiss() {
        loadJob?.cancel()
        if (dialog.isShowing) dialog.dismiss()
    }
}
