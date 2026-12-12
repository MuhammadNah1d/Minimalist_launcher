package com.project250.Minimalist_launcher.ui

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.project250.Minimalist_launcher.R
import com.project250.Minimalist_launcher.data.AppModel

class AppDrawerAdapter(
    private val onAppClick: (AppModel) -> Unit,
    private val onAppLongClick: (AppModel) -> Unit
) : ListAdapter<AppModel, AppDrawerAdapter.AppViewHolder>(DiffCallback) {

    var textColor: Int = 0xFFFFFFFF.toInt()
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    var textSizeSp: Float = 22f
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    var textGravity: Int = Gravity.START
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val tv = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app, parent, false) as TextView
        return AppViewHolder(tv)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val app = getItem(position)
        holder.bind(app, textColor, textSizeSp, textGravity, onAppClick, onAppLongClick)
    }

    class AppViewHolder(private val textView: TextView) : RecyclerView.ViewHolder(textView) {
        fun bind(
            app: AppModel,
            color: Int,
            sizeSp: Float,
            gravity: Int,
            onClick: (AppModel) -> Unit,
            onLongClick: (AppModel) -> Unit
        ) {
            textView.text = app.appLabel
            textView.setTextColor(color)
            textView.textSize = sizeSp
            textView.gravity = gravity or Gravity.CENTER_VERTICAL
            textView.setOnClickListener { onClick(app) }
            textView.setOnLongClickListener {
                onLongClick(app)
                true
            }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<AppModel>() {
        override fun areItemsTheSame(oldItem: AppModel, newItem: AppModel): Boolean =
            oldItem.packageName == newItem.packageName &&
                oldItem.activityClassName == newItem.activityClassName &&
                oldItem.user == newItem.user

        override fun areContentsTheSame(oldItem: AppModel, newItem: AppModel): Boolean =
            oldItem == newItem
    }
}
