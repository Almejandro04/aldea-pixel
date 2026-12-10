package com.example.menu2

import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.ContextMenu
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    private lateinit var scene: VillageView
    private lateinit var titleBadge: TitleBadgeView
    private lateinit var timeButton: View
    private lateinit var phase: TextView
    private var selectedHouse = 0
    private val phaseAccent = intArrayOf(0xffd7e7c6.toInt(),0xffffc29f.toInt(),0xffbfcef5.toInt())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setSupportActionBar(findViewById<Toolbar>(R.id.toolbar))
        supportActionBar?.setDisplayShowTitleEnabled(false)
        scene = findViewById(R.id.village)
        titleBadge = findViewById(R.id.title_badge)
        timeButton = findViewById(R.id.time_button)
        phase = findViewById(R.id.phase)
        ViewCompat.addAccessibilityAction(scene, getString(R.string.sky_preview_action)) { _, _ ->
            requestSkyPreview()
        }
        scene.setOnKeyListener { _, key, event ->
            val activatesSky = key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_SPACE
            if (!activatesSky) false else {
                if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) requestSkyPreview()
                true
            }
        }
        registerForContextMenu(scene)
        scene.openHouse = { house -> selectedHouse = house; scene.showContextMenu() }
        scene.onPeriod = { period ->
            val accent = phaseAccent[period.ordinal]
            phase.setText(period.label)
            phase.setTextColor(accent)
            titleBadge.period = period
            (timeButton.background?.mutate() as? LayerDrawable)
                ?.findDrawableByLayerId(R.id.pixel_btn_fill)
                ?.setTint(accent)
        }
        timeButton.setOnClickListener { openClock(it) }
        findViewById<View>(R.id.house_button).setOnClickListener {
            AlertDialog.Builder(this).setTitle(R.string.choose_house)
                .setItems(R.array.house_names) { dialog, which ->
                    selectedHouse = which
                    dialog.dismiss()
                    scene.post { scene.showContextMenu() }
                }
                .show()
        }
        scene.restoreState(savedInstanceState)
        titleBadge.paused = scene.paused
    }

    private fun requestSkyPreview(): Boolean {
        if (scene.paused) {
            scene.announceForAccessibility(getString(R.string.sky_preview_paused))
            return false
        }
        scene.previewSky()
        return true
    }

    private fun openClock(anchor: View) {
        PopupMenu(this, anchor).apply {
            menuInflater.inflate(R.menu.sky_menu, menu)
            menu.findItem(scene.period.menuId).isChecked = true
            setOnMenuItemClickListener { item ->
                Period.entries.firstOrNull { it.menuId == item.itemId }?.let {
                    scene.setPeriod(it)
                    true
                } ?: false
            }
        }.show()
    }

    override fun onCreateContextMenu(menu: ContextMenu, v: View, info: ContextMenu.ContextMenuInfo?) {
        super.onCreateContextMenu(menu, v, info)
        menu.setHeaderTitle(resources.getStringArray(R.array.house_names)[selectedHouse])
        menuInflater.inflate(R.menu.house_menu, menu)
        menu.findItem(R.id.house_light).setTitle(if (scene.isLit(selectedHouse)) R.string.light_off else R.string.light_on)
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.house_out -> scene.sendAnimal(selectedHouse, false)
            R.id.house_visit -> scene.sendAnimal(selectedHouse, true)
            R.id.house_light -> scene.toggleLight(selectedHouse)
            else -> return super.onContextItemSelected(item)
        }
        return true
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.menu_help -> {
            AlertDialog.Builder(this).setTitle(R.string.help).setMessage(R.string.help_body)
                .setPositiveButton(android.R.string.ok, null).show()
            true
        }
        R.id.menu_motion -> {
            scene.paused = !scene.paused
            titleBadge.paused = scene.paused
            item.setTitle(if (scene.paused) R.string.resume_motion else R.string.pause_motion)
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(R.id.menu_motion)?.setTitle(if (scene.paused) R.string.resume_motion else R.string.pause_motion)
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        scene.saveState(outState)
        super.onSaveInstanceState(outState)
    }
}
