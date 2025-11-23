package com.bgbridge

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bgbridge.model.BgSample
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BgSamplesAdapter : ListAdapter<BgSample, BgSamplesAdapter.ViewHolder>(BgSampleDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_bg_sample, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val timeText: TextView = itemView.findViewById(R.id.sampleTimeText)
        private val bgValueText: TextView = itemView.findViewById(R.id.sampleBgValueText)
        private val trendText: TextView = itemView.findViewById(R.id.sampleTrendText)

        fun bind(sample: BgSample) {
            val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            timeText.text = dateFormat.format(Date(sample.timestamp))

            bgValueText.text = String.format(Locale.US, "%.1f mmol/L", sample.bgMmol)

            val arrow = sample.getTrendArrow()
            trendText.text = "${arrow.symbol} ${arrow.displayName}"
        }
    }

    private class BgSampleDiffCallback : DiffUtil.ItemCallback<BgSample>() {
        override fun areItemsTheSame(oldItem: BgSample, newItem: BgSample): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: BgSample, newItem: BgSample): Boolean {
            return oldItem == newItem
        }
    }
}
