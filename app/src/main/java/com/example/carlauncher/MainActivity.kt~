package com.example.carlauncher

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.location.LocationManager
import android.media.AudioManager
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.text.InputType
import android.view.*
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.net.wifi.WifiManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import org.json.JSONArray
import org.json.JSONObject
import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import java.text.SimpleDateFormat
import java.util.*
import java.net.URL

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("car", MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var trip: TextView
    private lateinit var todo: TextView
    private lateinit var service: TextView
    private lateinit var song: TextView
    private lateinit var play: TextView
    private lateinit var weather: TextView
    private lateinit var muteTile: TextView
    private lateinit var wifiTile: TextView
    private lateinit var btTile: TextView
    private var dark = false
    private var lastWeather = 0L

    private val tick = object : Runnable {
        override fun run() { refresh(); handler.postDelayed(this, 2000) }
    }

    private fun now(f: String) = SimpleDateFormat(f, Locale.US).format(Date())
    private fun km(key: String) = prefs.getFloat(key, 0f) / 1000f

    private fun refresh() {
        updatePlayerCache()
        val d = km("trip")
        val hours = prefs.getLong("tripMs", 0L) / 3600000f
        val used = d / prefs.getFloat("kmpl", 15f)
        val avgSpeed = if (hours > 0) d / hours else 0f
        val fuelCost = used * prefs.getFloat("price", 99f)
        trip.text = "🚗 TRIP: %.1f km  (%d min)\nAvg: %.0f km/h  •  Diesel: %.1f L (₹%.0f)\nToday: %.1f km  •  Month: %.1f km  •  Total: %.1f km".format(
            d, (hours * 60).toInt(), avgSpeed, used, fuelCost,
            km("d" + now("yyyyMMdd")), km("m" + now("yyyyMM")), km("total"))
        val open = todos().filter { it.startsWith("0|") }.map { "✓ " + it.drop(2) }
        todo.text = if (open.isEmpty()) "📝 TRIP TO-DOS\nTap to add tasks" else "📝 TRIP TO-DOS:\n" + open.take(4).joinToString("\n")
        val due = due()
        service.text = if (due.isEmpty()) "Service history\nNothing due" else "Due: " + due.joinToString()
        val c = player()
        val meta = c?.metadata
        song.text = if (!canReadSongs()) "Tap to show song names"
            else meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.let {
                it + "\n" + (meta.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "") } ?: "Nothing playing"
        play.text = if (c?.playbackState?.state == PlaybackState.STATE_PLAYING) "⏸" else "▶"
        updateMuteState()
        updateConnectivityState()
        if (System.currentTimeMillis() - lastWeather > 900_000) loadWeather()
    }

    private fun updateConnectivityState() {
        if (!::wifiTile.isInitialized || !::btTile.isInitialized) return
        val isWifiOn = try {
            getSystemService(WifiManager::class.java)?.isWifiEnabled == true
        } catch (e: Exception) {
            false
        }
        wifiTile.setTextColor(Color.parseColor(if (isWifiOn) "#FFFFFF" else if (dark) "#E6ECF5" else "#101828"))
        (wifiTile.background as? GradientDrawable)?.setColor(
            Color.parseColor(if (isWifiOn) "#1E88E5" else if (dark) "#171D27" else "#CBD5E8")
        )

        val isBtOn = try {
            getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
        } catch (e: Exception) {
            false
        }
        btTile.setTextColor(Color.parseColor(if (isBtOn) "#FFFFFF" else if (dark) "#E6ECF5" else "#101828"))
        (btTile.background as? GradientDrawable)?.setColor(
            Color.parseColor(if (isBtOn) "#1E88E5" else if (dark) "#171D27" else "#CBD5E8")
        )
    }

    private fun updateMuteState() {
        if (!::muteTile.isInitialized) return
        val audio = getSystemService(AudioManager::class.java)
        val muted = audio.isStreamMute(AudioManager.STREAM_MUSIC) || audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
        muteTile.setTextColor(Color.parseColor(if (muted) "#FFFFFF" else if (dark) "#E6ECF5" else "#101828"))
        (muteTile.background as? GradientDrawable)?.setColor(
            Color.parseColor(if (muted) "#C0392B" else if (dark) "#171D27" else "#CBD5E8")
        )
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        dark = prefs.getBoolean("dark", false)
        val root = row().apply { setBackgroundColor(Color.parseColor(if (dark) "#05070A" else "#AEB9CC")) }

        val left = column()
        trip = tile(left, "", 1.2f, 15f) { tripMenu() }
        todo = tile(left, "", 1f, 15f) { editTodos() }

        val middle = column()
        tile(middle, "Open Maps", 1f, 22f) { open(view("geo:0,0?q=")) }
        val places = row().also { middle.add(it, 1f) }
        for (name in listOf("Home", "Work")) {
            tile(places, name) { navigate(name) }.setOnLongClickListener { editPlace(name); true }
        }
        weather = tile(middle, "Weather and AQI", 0.8f, 16f) { lastWeather = 0 }
        service = tile(middle, "", 1f, 15f) { serviceMenu() }

        val right = column()
        song = tile(right, "", 1f, 15f) {
            if (!canReadSongs()) open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }.apply { maxLines = 2 }
        val media = row().also { right.add(it, 1.3f) }
        tile(media, "⏮", 1f, 24f) { player()?.transportControls?.skipToPrevious() ?: key(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
        play = tile(media, "▶", 1f, 30f) { playPause() }
        tile(media, "⏭", 1f, 24f) { player()?.transportControls?.skipToNext() ?: key(KeyEvent.KEYCODE_MEDIA_NEXT) }
        muteTile = tile(right, "Mute / unmute", 0.8f) {
            val audio = getSystemService(AudioManager::class.java)
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI)
            updateMuteState()
        }
        updateMuteState()
        val a = row().also { right.add(it, 1f) }
        tile(a, "Music", 1f, 14f) { openMusic() }.setOnLongClickListener { chooseMusic(); true }
        tile(a, "Videos", 1f, 14f) { open(packageManager.getLaunchIntentForPackage("com.google.android.youtube")) }
        wifiTile = tile(a, "Wi-Fi", 1f, 14f) { open(Intent(Settings.ACTION_WIFI_SETTINGS)) }
        val b = row().also { right.add(it, 1f) }
        btTile = tile(b, "Bluetooth", 1.3f, 13f) { open(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }.apply { maxLines = 1 }
        updateConnectivityState()
        tile(b, if (dark) "Light" else "Dark", 1f, 14f) { prefs.edit().putBoolean("dark", !dark).apply(); recreate() }
        tile(b, "Apps", 1f, 14f) { allApps() }

        for (c in listOf(left, middle, right)) root.add(c, 1f)
        setContentView(root)
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 1)
        else startTrip()
    }

    override fun onResume() { super.onResume(); handler.post(tick) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(tick) }
    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) {
        if (r.firstOrNull() == PackageManager.PERMISSION_GRANTED) { startTrip(); lastWeather = 0 }
    }
    private fun startTrip() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            startForegroundService(Intent(this, TripService::class.java))
        }
    }

    private fun row() = LinearLayout(this)
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun LinearLayout.add(v: View, weight: Float) {
        val across = orientation == LinearLayout.HORIZONTAL
        addView(v, LinearLayout.LayoutParams(if (across) 0 else -1, if (across) -1 else 0, weight).apply { setMargins(5, 5, 5, 5) })
    }
    private fun tile(parent: LinearLayout, label: String, weight: Float = 1f, size: Float = 18f, tap: () -> Unit) =
        TextView(this).apply {
            text = label; textSize = size; gravity = Gravity.CENTER
            setTextColor(Color.parseColor(if (dark) "#E6ECF5" else "#101828"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor(if (dark) "#171D27" else "#CBD5E8")); cornerRadius = 16f
            }
            setOnClickListener { tap(); refresh() }
            parent.add(this, weight)
        }

    private fun open(i: Intent?) {
        try { startActivity(i!!) } catch (e: Exception) { Toast.makeText(this, "No app found for this", Toast.LENGTH_SHORT).show() }
    }
    private fun view(uri: String) = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
    private fun list(title: String, items: List<String>, pick: (Int) -> Unit) {
        AlertDialog.Builder(this).setTitle(title).setItems(items.toTypedArray()) { _, i -> pick(i); refresh() }.show()
    }
    private fun form(title: String, fields: List<Pair<String, String>>, save: (List<String>) -> Unit) {
        val box = column()
        val inputs = fields.map { (h, v) -> EditText(this).apply { hint = h; setText(v); setSingleLine(); box.addView(this) } }
        AlertDialog.Builder(this).setTitle(title).setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton("Save") { _, _ -> save(inputs.map { it.text.toString().trim() }); refresh() }
            .setNegativeButton("Cancel", null).show()
    }

    private fun go(address: String) = open(view("google.navigation:q=" + Uri.encode(address)))
    private fun navigate(name: String) {
        val address = prefs.getString(name, null)
        if (address == null) editPlace(name) else go(address)
    }
    private fun editPlace(name: String) = form("$name address", listOf("Address" to prefs.getString(name, "")!!)) {
        prefs.edit().putString(name, it[0].ifBlank { null }).apply()
    }


    private fun tripMenu() = list("Trip", listOf("Reset trip", "Mileage and diesel price")) { i ->
        if (i == 0) prefs.edit().remove("trip").remove("tripMs").apply()
        else form("Mileage and price", listOf("km per litre" to "${prefs.getFloat("kmpl", 15f)}", "₹ per litre" to "${prefs.getFloat("price", 99f)}")) {
            val k = it[0].toFloatOrNull()
            val r = it[1].toFloatOrNull()
            if (k != null && k > 0 && r != null) prefs.edit().putFloat("kmpl", k).putFloat("price", r).apply()
        }
    }

    private fun todos() = prefs.getString("todos", "")!!.split("\n").filter { it.isNotBlank() }
    private fun saveTodos(l: List<String>) = prefs.edit().putString("todos", l.joinToString("\n")).apply()
    private fun editTodos() {
        val items = todos().toMutableList()
        AlertDialog.Builder(this).setTitle("Trip to-dos")
            .setMultiChoiceItems(items.map { it.drop(2) }.toTypedArray(), items.map { it.startsWith("1|") }.toBooleanArray()) { _, i, done ->
                items[i] = (if (done) "1|" else "0|") + items[i].drop(2); saveTodos(items)
            }
            .setPositiveButton("Add") { _, _ -> form("New to-do", listOf("What to do" to "")) { if (it[0].isNotBlank()) saveTodos(items + ("0|" + it[0])) } }
            .setNeutralButton("Clear done") { _, _ -> saveTodos(items.filter { it.startsWith("0|") }) }
            .setNegativeButton("Close", null).show()
    }

    private fun records(): JSONArray {
        val jsonStr = prefs.getString("service", "[]") ?: "[]"
        return try {
            JSONArray(jsonStr)
        } catch (e: Exception) {
            if (!prefs.contains("service_backup")) {
                prefs.edit().putString("service_backup", jsonStr).apply()
            }
            runOnUiThread {
                AlertDialog.Builder(this)
                    .setTitle("Service History Corrupted")
                    .setMessage("Stored service history data is corrupted. New saves and edits are blocked until resolved.")
                    .setPositiveButton("OK", null)
                    .show()
            }
            JSONArray()
        }
    }
    private fun odometer() = prefs.getFloat("odo", 0f) + km("total") - prefs.getFloat("odoAt", 0f)
    private fun due(): List<String> {
        val all = records()
        if (prefs.contains("service_backup")) return emptyList()
        val latest = (0 until all.length()).map { all.getJSONObject(it) }.associateBy { it.getString("type") }
        val soon = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() + 15L * 86400000))
        return latest.values.filter {
            val k = it.optString("nextKm").toFloatOrNull()
            val date = it.optString("nextDate")
            (k != null && odometer() >= k - 500) || (date.length == 10 && date <= soon)
        }.map { it.getString("type") }
    }
    private fun serviceMenu() = list("Service", listOf("Add record", "History")) { i ->
        if (prefs.contains("service_backup")) {
            Toast.makeText(this, "Service history data is corrupted. Please resolve corruption first.", Toast.LENGTH_SHORT).show()
            return@list
        }
        if (i == 0) {
            val types = listOf("Oil change", "Filters", "Wheel alignment", "Spare replaced", "PUC", "Insurance", "Other")
            list("What was done?", types) { addRecord(types[it]) }
        } else history()
    }
    private fun addRecord(type: String) {
        if (prefs.contains("service_backup")) {
            Toast.makeText(this, "Service history data is corrupted. Saving is blocked.", Toast.LENGTH_SHORT).show()
            return
        }
        form(type, listOf("Date (yyyy-mm-dd)" to now("yyyy-MM-dd"), "Odometer km" to "",
            "Cost ₹" to "", "Notes or part name" to "", "Next due km (optional)" to "", "Next due date yyyy-mm-dd (optional)" to "")) { v ->
            if (prefs.contains("service_backup")) return@form
            val all = records()
            if (prefs.contains("service_backup")) return@form
            val o = JSONObject().put("type", type)
            listOf("date", "km", "cost", "notes", "nextKm", "nextDate").forEachIndexed { index, keyName -> o.put(keyName, v[index]) }
            val e = prefs.edit().putString("service", all.put(o).toString())
            v[1].toFloatOrNull()?.let { if (it >= odometer()) e.putFloat("odo", it).putFloat("odoAt", km("total")) }
            e.apply()
        }
    }
    private fun history() {
        if (prefs.contains("service_backup")) {
            Toast.makeText(this, "Service history data is corrupted. Please resolve corruption first.", Toast.LENGTH_SHORT).show()
            return
        }
        val all = records()
        if (prefs.contains("service_backup")) return
        val rows = (all.length() - 1 downTo 0).map { val o = all.getJSONObject(it)
            "${o.getString("date")}  ${o.getString("type")}\n${o.optString("km")} km, ₹${o.optString("cost")}  ${o.optString("notes")}" }
        list("History (tap to delete)", rows) { i ->
            if (prefs.contains("service_backup")) return@list
            AlertDialog.Builder(this).setMessage("Delete this record?\n" + rows[i])
                .setPositiveButton("Delete") { _, _ ->
                    val cur = records()
                    if (!prefs.contains("service_backup")) {
                        cur.remove(cur.length() - 1 - i)
                        prefs.edit().putString("service", cur.toString()).apply()
                    }
                }
                .setNegativeButton("Keep", null).show()
        }
    }

    private var cachedPlayer: MediaController? = null

    private fun updatePlayerCache() {
        Thread {
            if (canReadSongs()) {
                try {
                    val sm = getSystemService(MediaSessionManager::class.java)
                    val all = sm.getActiveSessions(ComponentName(this, MediaListener::class.java))
                    cachedPlayer = all.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: all.firstOrNull()
                } catch (e: Exception) {
                    cachedPlayer = null
                }
            } else {
                cachedPlayer = null
            }
        }.start()
    }

    private fun canReadSongs() = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")?.contains(packageName) == true
    private fun player(): MediaController? = cachedPlayer

    private fun playPause() {
        val c = player()
        when {
            c?.playbackState?.state == PlaybackState.STATE_PLAYING -> {
                try { c.transportControls.pause() } catch (e: Exception) { key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
            }
            c != null -> {
                try { c.transportControls.play() } catch (e: Exception) { key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
            }
            canReadSongs() -> openMusic()
            else -> key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }
    private fun openMusic() {
        val app = prefs.getString("music", null)?.let { packageManager.getLaunchIntentForPackage(it) }
        if (app == null) chooseMusic() else open(app)
    }
    private fun chooseMusic() {
        val known = listOf("com.spotify.music", "com.google.android.apps.youtube.music", "in.krosbits.musicolet", "org.videolan.vlc")
        val local = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC), 0)
            .map { it.activityInfo.packageName }
        val apps = (known + local).distinct().filter { packageManager.getLaunchIntentForPackage(it) != null }
        if (apps.isEmpty()) { Toast.makeText(this, "Install a music app first", Toast.LENGTH_SHORT).show(); return }
        list("Choose music app", apps.map { packageManager.getApplicationLabel(packageManager.getApplicationInfo(it, 0)).toString() }) {
            prefs.edit().putString("music", apps[it]).apply()
            open(packageManager.getLaunchIntentForPackage(apps[it]))
        }
    }

    private fun key(code: Int) {
        val audio = getSystemService(AudioManager::class.java)
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }
    private fun allApps() {
        val apps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.loadLabel(packageManager).toString() to it.activityInfo.packageName }.sortedBy { it.first.lowercase() }
        AlertDialog.Builder(this).setTitle("All apps").setItems(apps.map { it.first }.toTypedArray()) { _, i ->
            open(packageManager.getLaunchIntentForPackage(apps[i].second))
        }.show()
    }
    private fun loadWeather() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        val lm = getSystemService(LocationManager::class.java)
        val loc = lm.getProviders(true).firstNotNullOfOrNull { lm.getLastKnownLocation(it) } ?: return
        lastWeather = System.currentTimeMillis()
        val at = "latitude=${loc.latitude}&longitude=${loc.longitude}"
        Thread {
            try {
                val forecast = JSONObject(URL("https://api.open-meteo.com/v1/forecast?$at&current=temperature_2m,weather_code").readText()).getJSONObject("current")
                val t = forecast.getDouble("temperature_2m")
                val code = forecast.getInt("weather_code")
                val status = getWeatherDescription(code)
                runOnUiThread { weather.text = "${t.toInt()}°C  $status" }
            } catch (e: Exception) { lastWeather = 0 }
        }.start()
    }

    private fun getWeatherDescription(code: Int): String {
        return when (code) {
            0 -> "Sunny"
            1, 2 -> "Partly cloudy"
            3 -> "Cloudy"
            45, 48 -> "Foggy"
            51, 53, 55, 56, 57 -> "Drizzle"
            61, 63, 66, 80, 81 -> "Rainy"
            65, 67, 82 -> "Heavy rain"
            71, 73, 75, 77, 85, 86 -> "Snowy"
            95, 96, 99 -> "Thunderstorm"
            else -> "Fair"
        }
    }
    @Deprecated("A home screen ignores Back") override fun onBackPressed() {}
}
