package riiwa.shalattime.app

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import riiwa.shalattime.app.data.Prefs
import riiwa.shalattime.app.data.TrackerStore
import riiwa.shalattime.app.location.LocationResolver
import riiwa.shalattime.app.online.NetworkResult
import riiwa.shalattime.app.online.OverpassClient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Nearby mosques (OpenStreetMap via Overpass, free, no key, no Google).
 * Fetches on demand only; the last good result is cached and shown
 * (marked cached) when the network fails. No map view in 0.0.2 — list +
 * distance + compass direction + open-in-external-maps intent instead.
 */
class MosquesActivity : AppCompatActivity() {

    private lateinit var store: TrackerStore
    private lateinit var prefs: Prefs
    private lateinit var tvStatus: TextView
    private var mosques = listOf<OverpassClient.Mosque>()
    private var adapter: MosqueAdapter? = null
    private var lat = 0.0
    private var lon = 0.0
    private var label = ""
    private var fetching = false

    private val compassKeys = listOf(
        R.string.dir_n, R.string.dir_ne, R.string.dir_e, R.string.dir_se,
        R.string.dir_s, R.string.dir_sw, R.string.dir_w, R.string.dir_nw
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mosques)
        store = TrackerStore(this)
        prefs = Prefs(this)
        tvStatus = findViewById(R.id.tvStatus)

        val loc = LocationResolver.resolveSync(this, prefs)
        lat = loc.lat
        lon = loc.lon
        label = loc.label

        val rv = findViewById<RecyclerView>(R.id.rvMosques)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = MosqueAdapter()
        rv.adapter = adapter

        findViewById<Button>(R.id.btnRefresh).setOnClickListener { fetch(true) }
        showCachedOrFetch()
    }

    private fun showCachedOrFetch() {
        val cached = store.mosqueCacheJson
        if (cached != null && store.mosqueCacheLat != 0f) {
            val parsed = OverpassClient.parse(
                cached, store.mosqueCacheLat.toDouble(), store.mosqueCacheLon.toDouble()
            )
            if (parsed != null && parsed.isNotEmpty()) {
                // Recompute distance/bearing from the CURRENT location.
                mosques = parsed.map {
                    it.copy(
                        distanceM = OverpassClient.haversineM(lat, lon, it.lat, it.lon),
                        bearingDeg = OverpassClient.bearing(lat, lon, it.lat, it.lon)
                    )
                }.sortedBy { it.distanceM }
                adapter?.notifyDataSetChanged()
                val whenStr = SimpleDateFormat("d MMM HH:mm", Locale.getDefault())
                    .format(Date(store.mosqueCacheAt))
                tvStatus.text = getString(R.string.mosques_cached, whenStr, mosques.size)
                return
            }
        }
        fetch(false)
    }

    private fun fetch(manual: Boolean) {
        if (fetching) return
        fetching = true
        tvStatus.text = getString(R.string.mosques_fetching, label)
        Thread {
            val result = OverpassClient.fetchRawResult(lat, lon)
            val body = (result as? NetworkResult.Success)?.value
            val res = body?.let { OverpassClient.parse(it, lat, lon) }
            runOnUiThread {
                fetching = false
                if (res == null) {
                    val reason = (result as? NetworkResult.Failure)?.reason ?: "network_error"
                    val reasonText = riiwa.shalattime.app.online.reasonLabel(reason)
                    tvStatus.text = if (mosques.isEmpty()) {
                        getString(R.string.mosques_fetch_failed_reason, label, reasonText)
                    } else {
                        getString(R.string.mosques_refresh_failed_reason, reasonText)
                    }
                    return@runOnUiThread
                }
                mosques = res
                adapter?.notifyDataSetChanged()
                tvStatus.text = getString(R.string.mosques_found, res.size, label)
                // Cache the raw response for the offline path.
                store.mosqueCacheJson = body
                store.mosqueCacheAt = System.currentTimeMillis()
                store.mosqueCacheLat = lat.toFloat()
                store.mosqueCacheLon = lon.toFloat()
            }
        }.start()
    }

    private fun formatDistance(m: Double): String = when {
        m < 1000 -> getString(R.string.mosques_meters, m.toInt())
        else -> getString(R.string.mosques_km, m / 1000)
    }

    private fun showDetails(m: OverpassClient.Mosque) {
        val dir = getString(compassKeys[OverpassClient.compassIndex(m.bearingDeg)])
        AlertDialog.Builder(this)
            .setTitle(m.name.ifBlank { getString(R.string.mosques_unnamed) })
            .setMessage(
                getString(R.string.mosques_details, formatDistance(m.distanceM), dir) +
                    "\n" + getString(R.string.mosques_coords, m.lat, m.lon)
            )
            .setPositiveButton(R.string.mosques_open_maps) { _, _ ->
                val uri = Uri.parse("geo:${m.lat},${m.lon}?q=${m.lat},${m.lon}")
                val intent = Intent(Intent.ACTION_VIEW, uri)
                if (intent.resolveActivity(packageManager) != null) startActivity(intent)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    inner class MosqueAdapter : RecyclerView.Adapter<MosqueAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.tvName)
            val meta: TextView = v.findViewById(R.id.tvMeta)
        }

        override fun onCreateViewHolder(p: ViewGroup, t: Int): VH = VH(
            LayoutInflater.from(p.context).inflate(R.layout.item_mosque, p, false)
        )

        override fun onBindViewHolder(h: VH, pos: Int) {
            val m = mosques[pos]
            h.name.text = m.name.ifBlank { getString(R.string.mosques_unnamed) }
            val dir = getString(compassKeys[OverpassClient.compassIndex(m.bearingDeg)])
            h.meta.text = "${formatDistance(m.distanceM)} • $dir"
            h.itemView.setOnClickListener { showDetails(m) }
        }

        override fun getItemCount() = mosques.size
    }
}
