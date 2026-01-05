package com.example.chess

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

class ThemeSelectionDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireContext())

        // Inflate custom layout
        val inflater = LayoutInflater.from(requireContext())
        val view = inflater.inflate(R.layout.dialog_theme_selection, null)

        val radioGroup = view.findViewById<RadioGroup>(R.id.themeRadioGroup)
        val currentTheme = ThemeManager.getSavedTheme(requireContext())

        // Create radio buttons for each theme
        ThemeManager.getAvailableThemes().forEach { themeId ->
            val radioButton = RadioButton(requireContext()).apply {
                text = ThemeManager.themeNames[themeId]
                tag = themeId
                id = View.generateViewId()

                // Set text color to be visible in dialog
                setTextColor(Color.BLACK)

                // Check current theme
                isChecked = themeId == currentTheme
            }

            // Add theme color preview
            val colors = ThemeManager.boardColors[themeId]
            colors?.let { (lightColorRes, darkColorRes) ->
                val lightColor = requireContext().getColor(lightColorRes)
                val darkColor = requireContext().getColor(darkColorRes)

                // Create a small color preview
                radioButton.setCompoundDrawablesWithIntrinsicBounds(
                    createColorDrawable(lightColor, darkColor),
                    null, null, null
                )
                radioButton.compoundDrawablePadding = 16
            }

            radioGroup.addView(radioButton)
        }

        builder.setView(view)
            .setTitle("Choose Theme")
            .setPositiveButton("Apply") { _, _ ->
                val selectedId = radioGroup.checkedRadioButtonId
                val selectedRadioButton = view.findViewById<RadioButton>(selectedId)
                val selectedTheme = selectedRadioButton.tag as String

                if (selectedTheme != currentTheme) {
                    ThemeManager.saveTheme(requireContext(), selectedTheme)
                    (requireActivity() as MainActivity).restartWithTheme()
                }
            }
            .setNegativeButton("Cancel", null)

        return builder.create()
    }

    private fun createColorDrawable(lightColor: Int, darkColor: Int): android.graphics.drawable.Drawable {
        return object : android.graphics.drawable.Drawable() {
            override fun draw(canvas: android.graphics.Canvas) {
                val paint = android.graphics.Paint().apply {
                    isAntiAlias = true
                }

                val size = 40f
                val padding = 2f

                // Draw light square
                paint.color = lightColor
                canvas.drawRect(0f, 0f, size, size, paint)

                // Draw dark square
                paint.color = darkColor
                canvas.drawRect(size - padding, padding, size, size - padding, paint)
                canvas.drawRect(padding, size - padding, size - padding, size, paint)
            }

            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT

            override fun getIntrinsicWidth(): Int = 60
            override fun getIntrinsicHeight(): Int = 60
        }
    }
}