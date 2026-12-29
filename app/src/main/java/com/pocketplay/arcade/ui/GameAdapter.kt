package com.pocketplay.arcade.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pocketplay.arcade.core.GameEntry
import com.pocketplay.arcade.databinding.ItemGameCardBinding

class GameAdapter(
    private val onClick: (GameEntry) -> Unit
) : RecyclerView.Adapter<GameAdapter.GameViewHolder>() {

    private val items = mutableListOf<GameEntry>()

    fun submitList(newItems: List<GameEntry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GameViewHolder {
        val binding = ItemGameCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GameViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GameViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class GameViewHolder(
        private val binding: ItemGameCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: GameEntry) {
            binding.gameTitle.text = entry.title
            binding.gameMeta.text = formatSize(entry.sizeBytes)
            binding.root.setOnClickListener { onClick(entry) }
        }

        private fun formatSize(bytes: Long): String {
            val mb = bytes / (1024f * 1024f)
            return if (mb >= 1f) String.format("%.1f MB", mb) else "${bytes / 1024} KB"
        }
    }
}
