/*
 *  Copyright (c) 2026 Akshay Srinivasan <akssri@vakra.xyz>

 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.

 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.

 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.akssri.krkey.ui

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.akssri.krkey.R

/**
 * RecyclerView-based candidate display.
 * Replaces dynamic TextView creation with view recycling.
 * Performance: Eliminates GC pressure from repeated view allocation.
 */
class CandidateView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0,
    ) : RecyclerView(context, attrs, defStyleAttr) {
        private val adapter = CandidateAdapter()
        private var onCandidateClickListener: ((String, String) -> Unit)? = null

        init {
            layoutManager = LinearLayoutManager(context, HORIZONTAL, false)
            setAdapter(adapter)
            overScrollMode = OVER_SCROLL_NEVER
            isHorizontalScrollBarEnabled = false
        }

        /**
         * Show candidate words.
         * @param words List of candidate words
         * @param shouldCapitalize Whether to capitalize first letter
         * @param typed The word as typed, shown first exactly as is (never capitalized)
         */
        fun showCandidates(
            words: List<String>,
            shouldCapitalize: Boolean = false,
            typed: String? = null,
        ) {
            adapter.updateCandidates(words, shouldCapitalize, typed)
        }

        /**
         * Clipboard chip, shown in place of candidates whenever there are none.
         * @param label Text to show (already shortened), or null for no chip
         * @param onClick Called when the chip is tapped
         */
        fun setClipboardChip(
            label: String?,
            onClick: (() -> Unit)?,
        ) {
            adapter.setClipboardChip(label, onClick)
        }

        /**
         * Set click listener for candidate selection.
         * @param listener Called with (displayWord, originalWord)
         */
        fun setOnCandidateClickListener(listener: (String, String) -> Unit) {
            onCandidateClickListener = listener
            adapter.setClickListener(listener)
        }

        /**
         * Adapter for candidate words with ViewHolder pattern.
         */
        private inner class CandidateAdapter : RecyclerView.Adapter<CandidateViewHolder>() {
            private var candidates: List<String> = emptyList()
            private var capitalize: Boolean = false
            private var typed: String? = null // shown first, as is
            private var clickListener: ((String, String) -> Unit)? = null
            private var clipLabel: String? = null
            private var clipClick: (() -> Unit)? = null

            private val showingClip get() = candidates.isEmpty() && clipLabel != null

            fun setClipboardChip(
                label: String?,
                onClick: (() -> Unit)?,
            ) {
                clipClick = onClick
                if (label == clipLabel) return // called on every edit: redraw only on change
                clipLabel = label
                notifyDataSetChanged()
            }

            fun updateCandidates(
                words: List<String>,
                shouldCapitalize: Boolean,
                typedWord: String?,
            ) {
                capitalize = shouldCapitalize
                typed = typedWord
                // The typed word first; a prediction that would show the same is left out
                candidates =
                    if (typedWord == null) {
                        words
                    } else {
                        listOf(typedWord) + words.filter { displayed(it) != typedWord }
                    }
                notifyDataSetChanged()
            }

            private fun displayed(word: String) = if (capitalize) word.replaceFirstChar { it.uppercase() } else word

            fun setClickListener(listener: (String, String) -> Unit) {
                clickListener = listener
            }

            override fun onCreateViewHolder(
                parent: ViewGroup,
                viewType: Int,
            ): CandidateViewHolder {
                val textView =
                    TextView(parent.context).apply {
                        textSize = 16f
                        setPadding(30, 0, 30, 0)
                        gravity = Gravity.CENTER
                        setTextColor(ContextCompat.getColor(context, R.color.key_text_color))
                        maxLines = 1
                        background = ContextCompat.getDrawable(context, R.drawable.key_bg)
                        layoutParams =
                            LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            ).apply {
                                setMargins(8, 4, 8, 4)
                            }
                    }
                return CandidateViewHolder(textView)
            }

            override fun onBindViewHolder(
                holder: CandidateViewHolder,
                position: Int,
            ) {
                if (showingClip) {
                    holder.bindClip(clipLabel!!, clipClick)
                    return
                }
                val originalWord = candidates[position]
                val displayWord = if (position == 0 && typed != null) originalWord else displayed(originalWord)
                holder.bind(displayWord, originalWord, clickListener)
            }

            override fun getItemCount(): Int = if (showingClip) 1 else candidates.size
        }

        /**
         * ViewHolder for candidate word.
         */
        private class CandidateViewHolder(private val textView: TextView) :
            RecyclerView.ViewHolder(textView) {
            fun bind(
                displayWord: String,
                originalWord: String,
                clickListener: ((String, String) -> Unit)?,
            ) {
                textView.text = displayWord
                textView.setOnClickListener {
                    clickListener?.invoke(displayWord, originalWord)
                }
            }

            fun bindClip(
                label: String,
                onClick: (() -> Unit)?,
            ) {
                textView.text = label
                textView.setOnClickListener { onClick?.invoke() }
            }
        }
    }
