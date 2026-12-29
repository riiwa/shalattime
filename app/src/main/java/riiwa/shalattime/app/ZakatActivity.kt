package riiwa.shalattime.app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import riiwa.shalattime.app.data.TrackerStore
import riiwa.shalattime.app.data.ZakatEngine
import riiwa.shalattime.app.online.GoldPriceClient
import riiwa.shalattime.app.online.NetworkResult
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Zakat calculator — zakat maal 2.5% above nisab, plus zakat fitrah.
 *
 * Engine: pure-Kotlin port of mihrab-phone's `zakat_engine.dart` rules
 * (gold nisab 85 g, silver 595 g, rate 2.5%; data-driven madhhab table).
 * Default for Indonesia: Shafii, gold basis. Hanafi tests the pooled
 * wealth against the lower of the two nisabs. Prices entered manually
 * in IDR, or fetched online on tap; offline fallback = last saved price,
 * never blank (stale after 3 h, per the mihrab-phone price pattern).
 * Fitrah follows the Indonesian MUI convention: 2.5 kg of rice (or 3.5 L)
 * per person — the Shafii 1 sha' is ~2.5–2.7 kg; MUI uses 2.5 kg.
 */
class ZakatActivity : AppCompatActivity() {

    private lateinit var store: TrackerStore
    private lateinit var etWealth: EditText
    private lateinit var etGoldPrice: EditText
    private lateinit var etSilverPrice: EditText
    private lateinit var etPeople: EditText
    private lateinit var etRicePrice: EditText
    private lateinit var spMadhhab: Spinner
    private lateinit var tvMaalResult: TextView
    private lateinit var tvFitrahResult: TextView
    private lateinit var tvGoldSource: TextView

    private val madhhabs = listOf(
        ZakatEngine.Madhhab.SHAFII,
        ZakatEngine.Madhhab.HANAFI,
        ZakatEngine.Madhhab.MALIKI,
        ZakatEngine.Madhhab.HANBALI
    )

    private val idr = NumberFormat.getInstance(Locale("in", "ID")).apply {
        maximumFractionDigits = 0
    }

    private fun parseLong(et: EditText): Long = et.text.toString()
        .replace("[^0-9]".toRegex(), "").toLongOrNull() ?: 0L

    private fun madhhabName(m: ZakatEngine.Madhhab): String = when (m) {
        ZakatEngine.Madhhab.SHAFII -> getString(R.string.zakat_madhhab_shafii)
        ZakatEngine.Madhhab.HANAFI -> getString(R.string.zakat_madhhab_hanafi)
        ZakatEngine.Madhhab.MALIKI -> getString(R.string.zakat_madhhab_maliki)
        ZakatEngine.Madhhab.HANBALI -> getString(R.string.zakat_madhhab_hanbali)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_zakat)
        store = TrackerStore(this)

        etWealth = findViewById(R.id.etWealth)
        etGoldPrice = findViewById(R.id.etGoldPrice)
        etSilverPrice = findViewById(R.id.etSilverPrice)
        etPeople = findViewById(R.id.etPeople)
        etRicePrice = findViewById(R.id.etRicePrice)
        spMadhhab = findViewById(R.id.spMadhhab)
        tvMaalResult = findViewById(R.id.tvMaalResult)
        tvFitrahResult = findViewById(R.id.tvFitrahResult)
        tvGoldSource = findViewById(R.id.tvGoldSource)

        if (store.goldPricePerGram > 0) etGoldPrice.setText(store.goldPricePerGram.toString())
        if (store.silverPricePerGram > 0) etSilverPrice.setText(store.silverPricePerGram.toString())
        if (store.ricePricePerKg > 0) etRicePrice.setText(store.ricePricePerKg.toString())
        updateGoldSourceLabel()

        spMadhhab.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            madhhabs.map { madhhabName(it) }
        )
        spMadhhab.setSelection(0) // Shafii (Indonesia default)

        val saver = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                store.goldPricePerGram = parseLong(etGoldPrice)
                store.silverPricePerGram = parseLong(etSilverPrice)
                store.ricePricePerKg = parseLong(etRicePrice)
            }
        }
        etGoldPrice.addTextChangedListener(saver)
        etSilverPrice.addTextChangedListener(saver)
        etRicePrice.addTextChangedListener(saver)

        findViewById<Button>(R.id.btnRefreshGold).setOnClickListener { refreshGoldPrice() }
        findViewById<Button>(R.id.btnCalcMaal).setOnClickListener { calcMaal() }
        findViewById<Button>(R.id.btnCalcFitrah).setOnClickListener { calcFitrah() }
    }

    private fun updateGoldSourceLabel() {
        val base = store.goldPriceSource?.let { getString(R.string.zakat_gold_source, it) }
            ?: getString(R.string.zakat_gold_source_none)
        val fetchedAt = store.goldPriceFetchedAt
        val stale = fetchedAt > 0 &&
            System.currentTimeMillis() - fetchedAt > 3 * 3600_000L
        tvGoldSource.text = if (stale) "$base\n${getString(R.string.zakat_price_stale)}" else base
    }

    private fun refreshGoldPrice() {
        tvGoldSource.text = getString(R.string.zakat_fetching)
        Thread {
            val result = GoldPriceClient.fetchResult()
            runOnUiThread {
                val res = (result as? NetworkResult.Success)?.value
                if (res == null) {
                    val reason = (result as? NetworkResult.Failure)?.reason ?: "network_error"
                    Toast.makeText(this, getString(R.string.zakat_fetch_failed_reason, riiwa.shalattime.app.online.reasonLabel(reason)), Toast.LENGTH_LONG).show()
                    updateGoldSourceLabel()
                    return@runOnUiThread
                }
                store.goldPricePerGram = res.idrPerGram
                store.goldPriceFetchedAt = System.currentTimeMillis()
                etGoldPrice.setText(res.idrPerGram.toString())
                val today = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date())
                store.goldPriceSource = getString(
                    R.string.zakat_gold_online, today,
                    idr.format(res.usdPerOz), idr.format(res.usdIdr)
                )
                updateGoldSourceLabel()
            }
        }.start()
    }

    private fun calcMaal() {
        val wealth = parseLong(etWealth)
        val gold = parseLong(etGoldPrice)
        val silver = parseLong(etSilverPrice)
        if (gold <= 0 && silver <= 0) {
            tvMaalResult.text = getString(R.string.zakat_need_price)
            return
        }
        val madhhab = madhhabs[spMadhhab.selectedItemPosition]
        val r = ZakatEngine.calcMaal(wealth, gold, silver, madhhab)
        val sb = StringBuilder()
        sb.append(getString(R.string.zakat_madhhab_used, madhhabName(madhhab))).append("\n")
        if (r.nisabGold > 0) {
            sb.append(getString(R.string.zakat_nisab_gold, idr.format(r.nisabGold))).append("\n")
        }
        if (r.nisabSilver > 0) {
            sb.append(getString(R.string.zakat_nisab_silver, idr.format(r.nisabSilver))).append("\n")
        }
        if (!r.due) {
            sb.append("\n").append(getString(R.string.zakat_not_due, idr.format(wealth)))
        } else {
            sb.append("\n").append(
                getString(R.string.zakat_due, idr.format(r.zakat), idr.format(wealth))
            )
        }
        tvMaalResult.text = sb.toString()
    }

    private fun calcFitrah() {
        val people = parseLong(etPeople)
        val rice = parseLong(etRicePrice)
        if (people <= 0) {
            tvFitrahResult.text = getString(R.string.zakat_fitrah_need_people)
            return
        }
        if (rice <= 0) {
            tvFitrahResult.text = getString(R.string.zakat_fitrah_need_price)
            return
        }
        val r = ZakatEngine.calcFitrah(people, rice)
        tvFitrahResult.text = getString(
            R.string.zakat_fitrah_result, r.people, r.kgTotal,
            idr.format(r.pricePerKg), idr.format(r.total)
        )
    }
}
