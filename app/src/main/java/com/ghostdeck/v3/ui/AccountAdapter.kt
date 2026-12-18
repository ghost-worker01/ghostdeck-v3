package com.ghostdeck.v3.ui

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.ghostdeck.v3.databinding.ItemAccountSlotBinding
import com.ghostdeck.v3.model.AccountSlot
import com.ghostdeck.v3.model.AccountStatus
import java.io.File

class AccountAdapter(
    private val items: MutableList<AccountSlot>,
    private val onClick: (AccountSlot) -> Unit,
    private val onEdit: (AccountSlot) -> Unit,
    private val onMore: (View, AccountSlot) -> Unit
) : RecyclerView.Adapter<AccountAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemAccountSlotBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAccountSlotBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val slot = items[position]
        with(holder.binding) {
            tvAccountName.text = slot.name
            val netLabel = if (slot.proxyConfig.isBlank()) "DIRECT" else "PROXY"
            val statusLabel = when (slot.status) {
                AccountStatus.WORKING -> "● Working"
                AccountStatus.WARM_STANDBY -> "● Warm"
                AccountStatus.LOGGED_OUT -> "○ Tap to sign in"
            }
            tvAccountMeta.text = "$statusLabel • $netLabel"

            val avatarFile = slot.avatarPath?.let { File(it) }
            if (avatarFile != null && avatarFile.exists()) {
                ivAvatar.setImageBitmap(BitmapFactory.decodeFile(avatarFile.absolutePath))
                ivAvatar.visibility = View.VISIBLE
                tvAvatarNumber.visibility = View.GONE
            } else {
                ivAvatar.visibility = View.GONE
                tvAvatarNumber.visibility = View.VISIBLE
                tvAvatarNumber.text = slot.id.toString()
            }

            root.setOnClickListener { onClick(slot) }
            btnEdit.setOnClickListener { onEdit(slot) }
            btnMore.setOnClickListener { onMore(it, slot) }
        }
    }

    override fun getItemCount(): Int = items.size
}
