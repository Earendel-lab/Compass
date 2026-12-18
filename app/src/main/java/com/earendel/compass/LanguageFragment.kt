package com.earendel.compass

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.Fragment

class LanguageFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_language, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val list = view.findViewById<ViewGroup>(R.id.language_list)
        val selected = AppLanguages.selected()
        AppLanguages.tags.forEachIndexed { index, tag ->
            val row = layoutInflater.inflate(R.layout.item_language, list, false)
            row.setBackgroundResource(
                when (index) {
                    0 -> R.drawable.segment_top
                    AppLanguages.tags.lastIndex -> R.drawable.segment_bottom
                    else -> R.drawable.segment_middle
                }
            )
            row.findViewById<TextView>(R.id.language_name).text = AppLanguages.name(requireContext(), tag)
            row.findViewById<ImageView>(R.id.language_radio).apply {
                val checked = tag == selected
                setImageResource(if (checked) R.drawable.ic_radio_selected else R.drawable.ic_radio_unselected)
                scaleX = if (checked) 1.15f else 1f
                scaleY = scaleX
            }
            row.setOnClickListener {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
            }
            list.addView(row)
        }

        view.post { list.jumpDrawablesToCurrentState() }
    }
}
