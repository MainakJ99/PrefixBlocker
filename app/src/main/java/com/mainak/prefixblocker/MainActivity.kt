package com.mainak.prefixblocker

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("blocker_settings", Context.MODE_PRIVATE)
    }

    private lateinit var prefixList: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var statusDot: TextView
    private lateinit var enableButton: Button
    private lateinit var prefixInput: EditText
    private lateinit var historyList: LinearLayout
    private lateinit var historyCount: TextView

    private val navy = Color.rgb(24, 38, 65)
    private val green = Color.rgb(34, 145, 96)
    private val bgColor = Color.rgb(246, 248, 251)
    private val textColor = Color.rgb(35, 45, 60)
    private val muted = Color.rgb(120, 130, 145)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24.dp(), 30.dp(), 24.dp(), 30.dp())
            setBackgroundColor(navy)
        }

        header.addView(label("PREFIX BLOCKER", 13f, Color.LTGRAY, true))
        header.addView(label("Call protection", 28f, Color.WHITE, true))
        header.addView(label("Block unwanted calls by number prefix.", 14f, Color.LTGRAY))
        root.addView(header)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dp(), 20.dp(), 20.dp(), 24.dp())
        }

        // Screening status card
        val statusCard = card()
        statusCard.addView(label("CALL SCREENING", 12f, muted, true))

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        statusDot = label("●", 20f, green, true)
        statusText = label("Checking status...", 17f, textColor, true)

        statusRow.addView(statusDot)
        statusRow.addView(
            statusText,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        statusCard.addView(statusRow)

        enableButton = Button(this).apply {
            text = "Enable Call Blocking"
            setOnClickListener { requestScreeningRole() }
        }
        statusCard.addView(enableButton)
        content.addView(statusCard)

        // Add prefix card
        val addCard = card()
        addCard.addView(label("Add a blocked prefix", 19f, textColor, true))
        addCard.addView(label("Calls beginning with this prefix will be rejected.", 13f, muted))

        prefixInput = EditText(this).apply {
            hint = "e.g. 140"
            inputType = InputType.TYPE_CLASS_PHONE
            setSingleLine(true)
            setPadding(12.dp(), 8.dp(), 12.dp(), 8.dp())
            background = rounded(Color.rgb(246, 248, 251), 10.dp())
        }
        addCard.addView(prefixInput)

        val addButton = Button(this).apply {
            text = "Add prefix"
            setOnClickListener { addPrefix() }
        }
        addCard.addView(addButton)
        content.addView(addCard)

        // Prefix list card
        val listCard = card()
        listCard.addView(label("Blocked prefixes", 19f, textColor, true))
        listCard.addView(label("Your current blocking rules", 13f, muted))

        prefixList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        listCard.addView(prefixList)
        content.addView(listCard)

        // Blocked call history card
        val historyCard = card()
        val historyHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val historyTitle = label("Blocked call history", 19f, textColor, true)
        historyCount = label("0 calls", 12f, muted)

        historyHeader.addView(
            historyTitle,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        historyHeader.addView(historyCount)
        historyCard.addView(historyHeader)

        val clearButton = Button(this).apply {
            text = "Clear history"
            setTextColor(Color.rgb(190, 65, 65))
            setOnClickListener {
                prefs.edit().remove("blocked_call_history").apply()
                refreshHistory()
                Toast.makeText(this@MainActivity, "History cleared", Toast.LENGTH_SHORT).show()
            }
        }
        historyCard.addView(clearButton)

        historyList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        historyCard.addView(historyList)
        content.addView(historyCard)

        val scrollView = ScrollView(this).apply {
            addView(
                content,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        root.addView(
            scrollView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        setContentView(root)

        refreshList()
        refreshHistory()
        updateStatus()
    }

    private fun addPrefix() {
        val prefix = prefixInput.text.toString().filter { it.isDigit() }
        if (prefix.isEmpty()) {
            Toast.makeText(this, "Enter a valid prefix", Toast.LENGTH_SHORT).show()
            return
        }

        val updated = getPrefixes().toMutableSet().apply { add(prefix) }
        prefs.edit().putStringSet("blocked_prefixes", updated).apply()

        prefixInput.text.clear()
        refreshList()
        Toast.makeText(this, "Prefix added", Toast.LENGTH_SHORT).show()
    }

    private fun getPrefixes(): Set<String> {
        return (prefs.getStringSet("blocked_prefixes", emptySet()) ?: emptySet())
            .filter { it.isNotBlank() }
            .toSet()
    }

    private fun refreshList() {
        prefixList.removeAllViews()
        val prefixes = getPrefixes().sorted()

        if (prefixes.isEmpty()) {
            prefixList.addView(label("No prefixes added yet.", 14f, muted))
            return
        }

        prefixes.forEachIndexed { index, prefix ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 10.dp(), 0, 10.dp())
            }

            val number = label(prefix, 17f, textColor, true)
            val remove = Button(this).apply {
                text = "Remove"
                setTextColor(Color.rgb(190, 65, 65))
                setOnClickListener {
                    val updated = getPrefixes().toMutableSet().apply { remove(prefix) }
                    prefs.edit().putStringSet("blocked_prefixes", updated).apply()
                    refreshList()
                }
            }

            row.addView(number, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(remove)
            prefixList.addView(row)

            if (index < prefixes.lastIndex) {
                prefixList.addView(divider(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, hairline()))
            }
        }
    }

    private fun updateStatus() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            statusText.text = "Requires Android 10 or higher"
            statusDot.setTextColor(muted)
            enableButton.visibility = View.GONE
            return
        }

        val roleManager = getSystemService(RoleManager::class.java)
        val enabled = roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true

        statusText.text = if (enabled) {
            "Call blocking is enabled"
        } else {
            "Call blocking is not enabled"
        }
        statusDot.setTextColor(if (enabled) green else muted)
        enableButton.visibility = if (enabled) View.GONE else View.VISIBLE
    }

    private fun requestScreeningRole() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            Toast.makeText(this, "Call screening requires Android 10+", Toast.LENGTH_LONG).show()
            return
        }

        val roleManager = getSystemService(RoleManager::class.java) ?: return

        if (!roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            Toast.makeText(this, "Call screening unavailable", Toast.LENGTH_LONG).show()
            return
        }

        if (roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
            updateStatus()
            return
        }

        @Suppress("DEPRECATION")
        startActivityForResult(
            roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING),
            100
        )
    }

    override fun onResume() {
        super.onResume()
        if (::statusText.isInitialized) {
            updateStatus()
            refreshHistory()
        }
    }

    private fun refreshHistory() {
        historyList.removeAllViews()

        val raw = prefs.getString("blocked_call_history", "[]") ?: "[]"
        val history = try {
            JSONArray(raw)
        } catch (_: JSONException) {
            JSONArray()
        }

        historyCount.text = "${history.length()} calls"

        if (history.length() == 0) {
            historyList.addView(label("No blocked calls yet.", 14f, muted))
            return
        }

        val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

        for (i in 0 until history.length()) {
            val item = history.optJSONObject(i) ?: continue
            val number = item.optString("number", "Unknown")
            val prefix = item.optString("prefix", "")
            val timestamp = item.optLong("timestamp", 0L)

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 12.dp(), 0, 12.dp())
            }

            row.addView(label(number, 17f, textColor, true))
            row.addView(label("Matched prefix: $prefix", 13f, green))
            if (timestamp > 0L) {
            row.addView(label(formatter.format(Date(timestamp)), 12f, muted))
        }
            historyList.addView(row)

            if (i < history.length() - 1) {
                historyList.addView(divider(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, hairline()))
            }
        }
    }

    private fun divider(): View = View(this).apply {
        setBackgroundColor(Color.rgb(235, 238, 242))
    }

    private fun hairline(): Int = maxOf(1, 1.dp())

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(18.dp(), 18.dp(), 18.dp(), 18.dp())
        background = rounded(Color.WHITE, 16.dp())
        elevation = 2.dp().toFloat()
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = 16.dp()
        }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(0, 5.dp(), 0, 5.dp())
        }

    private fun rounded(color: Int, radius: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()
}