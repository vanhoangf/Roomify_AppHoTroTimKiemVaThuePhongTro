package com.roomify.app.ui.student

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.RecyclerView
import com.roomify.app.R
import com.roomify.app.databinding.ActivityRoomSearchBinding

/**
 * Bố cục tìm kiếm khi xoay ngang.
 *
 * Header và Central Reactor Navigation vẫn cố định. Công cụ tìm kiếm,
 * trạng thái và danh sách phòng sử dụng chung một RecyclerView có chiều cao
 * giới hạn, không lồng RecyclerView vào ScrollView.
 */
internal class StudentRoomSearchScrollHelper(
    private val binding: ActivityRoomSearchBinding,
    private val roomAdapter: StudentRoomAdapter
) {
    private val combinedAdapter: ConcatAdapter
    private var roomsVisible = false

    init {
        val content = binding.searchContentContainer
        val recycler = binding.rvSearchRooms
        val controls = binding.searchControls
        val progress = binding.progressSearch
        val state = binding.stateContainer

        // Tái sử dụng ViewBinding và mọi listener hiện có, không nhân đôi ID.
        val progressParams = progress.layoutParams
        val stateParams = state.layoutParams
        (controls.parent as ViewGroup).removeView(controls)
        content.removeView(progress)
        content.removeView(state)

        val status = FrameLayout(content.context).apply {
            addView(progress, progressParams)
            addView(state, stateParams)
        }
        val header = LinearLayout(content.context).apply {
            orientation = LinearLayout.VERTICAL

            // RecyclerView đã có padding ngang 16dp cho các thẻ phòng.
            controls.setPaddingRelative(
                0, controls.paddingTop, 0, controls.paddingBottom
            )
            addView(controls, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            addView(status, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }

        // Vùng cuộn chiếm toàn bộ khoảng giữa hai thanh cố định.
        content.layoutParams = (content.layoutParams as ConstraintLayout.LayoutParams).apply {
            topToBottom = R.id.searchHeader
        }

        // Header là một item; các phòng vẫn được tái sử dụng bởi ListAdapter.
        // Tắt item animation ở bố cục ngang để tránh tạo hai holder cho header.
        combinedAdapter = ConcatAdapter(SearchHeaderAdapter(header))
        recycler.itemAnimator = null
        recycler.adapter = combinedAdapter
        recycler.visibility = View.VISIBLE
    }

    /** Chỉ ẩn/hiện các item phòng; công cụ và trạng thái luôn cuộn được. */
    fun setRoomsVisible(visible: Boolean) {
        if (roomsVisible == visible) return
        if (visible) {
            combinedAdapter.addAdapter(roomAdapter)
        } else {
            combinedAdapter.removeAdapter(roomAdapter)
        }
        roomsVisible = visible
    }

    private class SearchHeaderAdapter(
        private val header: View
    ) : RecyclerView.Adapter<SearchHeaderAdapter.HeaderHolder>() {

        class HeaderHolder(val container: FrameLayout) : RecyclerView.ViewHolder(container)

        override fun getItemCount(): Int = 1

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HeaderHolder {
            val container = FrameLayout(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            return HeaderHolder(container)
        }

        override fun onBindViewHolder(holder: HeaderHolder, position: Int) {
            if (header.parent === holder.container) return
            (header.parent as? ViewGroup)?.removeView(header)
            holder.container.addView(header, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }

        override fun onViewRecycled(holder: HeaderHolder) {
            // Giữ nguyên giá trị EditText, bộ lọc và lựa chọn sắp xếp.
            if (header.parent === holder.container) {
                holder.container.removeView(header)
            }
            super.onViewRecycled(holder)
        }
    }
}
