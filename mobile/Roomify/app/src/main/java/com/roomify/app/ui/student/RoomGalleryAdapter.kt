package com.roomify.app.ui.student

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.roomify.app.R
import com.roomify.app.databinding.ItemRoomGalleryImageBinding

class RoomGalleryAdapter(private val imageUrls: List<String>) : RecyclerView.Adapter<
    RoomGalleryAdapter.GalleryViewHolder
>() {
    // 01. HIỂN THỊ HÌNH ẢNH

    inner class GalleryViewHolder(
        private val binding: ItemRoomGalleryImageBinding
    ) : RecyclerView.ViewHolder(
        binding.root
    ) {
        fun bind(
            imageUrl: String,
            position: Int
        ) {
            binding.ivGalleryImage
                .contentDescription = "Ảnh phòng ${position + 1}"

            Glide.with(binding.ivGalleryImage)
                .load(imageUrl)
                .placeholder(R.drawable.student_room_placeholder)
                .error(R.drawable.student_room_placeholder)
                .fitCenter()
                .into(binding.ivGalleryImage)
        }
    }

    // 02. KHỞI TẠO VIEW HOLDER

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): GalleryViewHolder {
        val binding = ItemRoomGalleryImageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        binding.root.layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        return GalleryViewHolder(binding)
    }

    // 03. GẮN DỮ LIỆU

    override fun onBindViewHolder(
        holder: GalleryViewHolder,
        position: Int
    ) {
        holder.bind(
            imageUrls[position],
            position
        )
    }

    override fun getItemCount(): Int {
        return imageUrls.size
    }
}
