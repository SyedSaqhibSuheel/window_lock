package com.company.securelogin.phonekey

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.company.securelogin.phonekey.databinding.ItemChallengeBinding

class ChallengeAdapter(
    private val onApprove: (ChallengeItem) -> Unit,
    private val onDeny: (ChallengeItem) -> Unit
) : RecyclerView.Adapter<ChallengeAdapter.ChallengeViewHolder>() {

    private val items = mutableListOf<ChallengeItem>()

    fun submitList(newItems: List<ChallengeItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChallengeViewHolder {
        val binding = ItemChallengeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ChallengeViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChallengeViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ChallengeViewHolder(
        private val binding: ItemChallengeBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ChallengeItem) {
            binding.titleTextView.text = item.employeeName
            binding.detailsTextView.text = "Laptop: ${item.laptopName}\nPhone: ${item.phoneName}\n${item.id}"
            val enabled = item.status == "PENDING"
            binding.approveButton.isEnabled = enabled
            binding.denyButton.isEnabled = enabled
            binding.approveButton.setOnClickListener { onApprove(item) }
            binding.denyButton.setOnClickListener { onDeny(item) }
        }
    }
}
