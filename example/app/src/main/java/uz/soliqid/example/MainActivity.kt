package uz.soliqid.example

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.SpannableString
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import uz.soliqid.SoliqID
import uz.soliqid.SoliqIDConfig
import uz.soliqid.SoliqIDContract
import uz.soliqid.SoliqIDInfoType
import uz.soliqid.SoliqIDLanguage
import uz.soliqid.SoliqIDResult

/** SoliqID ulanishini ko'rsatuvchi ilova. Butun integratsiya `soliqId` launcher va `start` ichidagi bitta chaqiruv. */
class MainActivity : AppCompatActivity() {

    private val languages = listOf(
        "UZ" to SoliqIDLanguage.UZ,
        "ЎЗ" to SoliqIDLanguage.UZ_CYRILLIC,
        "RU" to SoliqIDLanguage.RU,
        "EN" to SoliqIDLanguage.EN,
        "QQ" to SoliqIDLanguage.KARAKALPAK,
    )

    private lateinit var auth: AuthStore
    private lateinit var languageGroup: RadioGroup
    private lateinit var typeGroup: RadioGroup
    private lateinit var pinflField: EditText
    private lateinit var seriesField: EditText
    private lateinit var numberField: EditText
    private lateinit var birthField: EditText
    private lateinit var guidField: EditText
    private lateinit var appGuidField: EditText
    private lateinit var resultSwitch: SwitchCompat
    private lateinit var debugSwitch: SwitchCompat
    private lateinit var output: TextView

    // Butun integratsiya: launcher va natija.
    private val soliqId = registerForActivityResult(SoliqIDContract()) { result ->
        output.text = when (result) {
            is SoliqIDResult.Completed -> {
                val map = result.event.toMap().toMutableMap()
                @Suppress("UNCHECKED_CAST")
                val data = (map["data"] as Map<String, Any>).toMutableMap()
                data["image"] = "<${result.event.imageBase64.length / 1024} KB base64>"
                map["data"] = data
                pretty(map)
            }
            SoliqIDResult.Cancelled -> "Bekor qilindi"
            is SoliqIDResult.Failure -> "Xato: ${result.error}"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "SoliqID Example ${SoliqID.VERSION}"
        auth = AuthStore(this)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(12))
        }

        // Doimiy (resurs) id'lar: ekran burilganda yoki jarayon o'ldirilib tiklanganda kiritilgan qiymatlar saqlanadi.
        languageGroup = segmented(
            languages.map { it.first },
            listOf(R.id.lang_0, R.id.lang_1, R.id.lang_2, R.id.lang_3, R.id.lang_4),
        )
        typeGroup = segmented(listOf("JSHSHIR", "Pasport"), listOf(R.id.type_0, R.id.type_1))
        typeGroup.setOnCheckedChangeListener { _, _ -> typeChanged() }

        pinflField = field(R.id.field_pinfl, "JSHSHIR: 12345678901234", InputType.TYPE_CLASS_NUMBER, Mask.PINFL)
        seriesField = field(
            R.id.field_series,
            "Pasport seriyasi: AB",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS,
            Mask.SERIES,
        )
        numberField = field(R.id.field_number, "Pasport raqami: 1234567", InputType.TYPE_CLASS_NUMBER, Mask.NUMBER)
        birthField = field(R.id.field_birth, "Tug'ilgan sana: 01.01.2000", InputType.TYPE_CLASS_NUMBER, Mask.BIRTH)
        guidField = field(R.id.field_guid, "guid (Auth bo'lmasa shu ishlatiladi)", InputType.TYPE_CLASS_TEXT, null)
        appGuidField = field(R.id.field_app_guid, "applicationGuid (ixtiyoriy)", InputType.TYPE_CLASS_TEXT, null)

        resultSwitch = SwitchCompat(this).apply { id = R.id.switch_result; text = "Natija ekrani"; isChecked = true }
        debugSwitch = SwitchCompat(this).apply {
            id = R.id.switch_debug
            text = "Debug build'ga ruxsat (faqat sinov)"
            isChecked = true
        }

        val start = Button(this).apply {
            text = "SoliqID ni boshlash"
            setOnClickListener { startTapped() }
        }
        output = TextView(this).apply {
            text = "Ma'lumotlarni kiriting va tugmani bosing"
            typeface = Typeface.MONOSPACE
            textSize = 12f
            setTextIsSelectable(true)
            setBackgroundColor(Color.parseColor("#F1F1F4"))
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        listOf(
            languageGroup, typeGroup, pinflField, seriesField, numberField, birthField,
            guidField, appGuidField, resultSwitch, debugSwitch, start, output,
        ).forEach { column.addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) }) }

        setContentView(ScrollView(this).apply { addView(column) })
        typeChanged()
    }

    // ── Auth ─────────────────────────────────────────────────────────────────

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // Login/parol saqlangan bo'lsa yashil, bo'lmasa qizil.
        val title = SpannableString("Auth").apply {
            setSpan(ForegroundColorSpan(if (auth.hasCredentials) Color.parseColor("#4CD964") else Color.parseColor("#FF6B6B")), 0, length, 0)
        }
        menu.add(0, MENU_AUTH, 0, title).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != MENU_AUTH) return super.onOptionsItemSelected(item)
        val login = EditText(this).apply { hint = "login"; setText(auth.login); inputType = InputType.TYPE_CLASS_TEXT }
        val password = EditText(this).apply {
            hint = "parol"
            setText(auth.password)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(login)
            addView(password)
        }
        AlertDialog.Builder(this)
            .setTitle("Auth (Basic)")
            .setMessage("Login va parol shifrlangan holda saqlanadi. Har tekshiruvdan oldin shular bilan token olinadi.")
            .setView(box)
            .setPositiveButton("Saqlash") { _, _ ->
                val l = login.text.toString()
                val p = password.text.toString()
                if (l.isEmpty() || p.isEmpty()) auth.clear() else auth.save(l, p)
                invalidateOptionsMenu()
            }
            .setNeutralButton("O'chirish") { _, _ ->
                auth.clear()
                invalidateOptionsMenu()
            }
            .setNegativeButton("Bekor", null)
            .show()
        return true
    }

    // ── Boshlash ─────────────────────────────────────────────────────────────

    private fun startTapped() {
        lifecycleScope.launch {
            // Auth (Basic) saqlangan bo'lsa shundan token olinadi, aks holda guid maydoni ishlatiladi.
            var guid = guidField.text.toString().trim()
            if (auth.hasCredentials) {
                output.text = "Token olinmoqda..."
                guid = try {
                    auth.fetchToken()
                } catch (e: Exception) {
                    output.text = "Token olishda xato: ${e.message}"
                    return@launch
                }
            } else if (guid.isEmpty()) {
                output.text = "Auth tugmasi (yuqori o'ngda) orqali login/parol kiriting yoki guid kiriting"
                return@launch
            }
            start(guid)
        }
    }

    private fun start(guid: String) {
        val isPinfl = typeGroup.checkedRadioButtonId == typeGroup.getChildAt(0).id
        val languageIndex = languageGroup.indexOfChild(languageGroup.findViewById(languageGroup.checkedRadioButtonId))
        val config = SoliqIDConfig(
            infoType = if (isPinfl) SoliqIDInfoType.PINFL else SoliqIDInfoType.PASSPORT,
            pinfl = pinflField.text.toString(),
            passportSeries = seriesField.text.toString(),
            passportNumber = numberField.text.toString(),
            birthDate = birthField.text.toString(),
            guid = guid,
            applicationGuid = appGuidField.text.toString().ifBlank { null },
            language = languages[languageIndex].second,
            showsResultScreen = resultSwitch.isChecked,
            allowDebugger = debugSwitch.isChecked,
        )
        output.text = "SoliqID ochildi..."
        // Butun integratsiya shu bitta chaqiruv.
        soliqId.launch(config)
    }

    // ── Yordamchilar ─────────────────────────────────────────────────────────

    private fun typeChanged() {
        val isPinfl = typeGroup.checkedRadioButtonId == typeGroup.getChildAt(0).id
        pinflField.visibility = if (isPinfl) android.view.View.VISIBLE else android.view.View.GONE
        listOf(seriesField, numberField, birthField).forEach {
            it.visibility = if (isPinfl) android.view.View.GONE else android.view.View.VISIBLE
        }
    }

    private fun segmented(titles: List<String>, ids: List<Int>) = RadioGroup(this).apply {
        orientation = RadioGroup.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        titles.forEachIndexed { i, t ->
            addView(RadioButton(context).apply { id = ids[i]; text = t })
        }
        check(getChildAt(0).id)
    }

    /** Kiritish maskalari: seriya 2 ta katta harf, raqam 7 ta raqam, sana dd.MM.yyyy, JSHSHIR 14 ta raqam. */
    private enum class Mask { PINFL, SERIES, NUMBER, BIRTH }

    private fun applyMask(mask: Mask, raw: String): String {
        val digits = raw.filter { it in '0'..'9' }
        return when (mask) {
            Mask.PINFL -> digits.take(14)
            Mask.NUMBER -> digits.take(7)
            Mask.SERIES -> raw.uppercase().filter { it in 'A'..'Z' }.take(2)
            Mask.BIRTH -> buildString {
                digits.take(8).forEachIndexed { i, c ->
                    if (i == 2 || i == 4) append('.')
                    append(c)
                }
            }
        }
    }

    private fun field(viewId: Int, hint: String, type: Int, mask: Mask?) = EditText(this).apply {
        id = viewId
        this.hint = hint
        inputType = type
        isSingleLine = true
        if (mask != null) {
            addTextChangedListener(object : TextWatcher {
                private var editing = false
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable) {
                    if (editing) return
                    val masked = applyMask(mask, s.toString())
                    if (masked != s.toString()) {
                        editing = true
                        s.replace(0, s.length, masked)
                        editing = false
                    }
                }
            })
            // Sana maskasida nuqta bor: raqamli klaviatura nuqtani ham chiqarishi uchun.
            if (mask == Mask.BIRTH) inputType = InputType.TYPE_CLASS_NUMBER
        }
    }

    private fun pretty(map: Map<String, Any?>, indent: String = ""): String = buildString {
        append("{\n")
        map.forEach { (k, v) ->
            append("$indent  $k: ")
            @Suppress("UNCHECKED_CAST")
            append(if (v is Map<*, *>) pretty(v as Map<String, Any?>, "$indent  ") else v.toString())
            append("\n")
        }
        append("$indent}")
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val MENU_AUTH = 1
    }
}
