package com.sigmastudio.linkwallet

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class VH(val box: LinearLayout, val src: TextView, val url: TextView) : RecyclerView.ViewHolder(box)

class MainActivity : AppCompatActivity() {

    private lateinit var db: Db
    private lateinit var chips: LinearLayout
    private lateinit var empty: TextView
    private lateinit var adapter: Adapter
    private val items = mutableListOf<Link>()
    private var filter: String? = null
    private val blue = 0xFF1E88E5.toInt()

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { startLinkService() }

    private fun Int.dp() = (this * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = Db(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(16.dp(), 24.dp(), 16.dp(), 8.dp())
        }

        root.addView(TextView(this).apply {
            text = "🔗 محفظة الروابط"
            textSize = 22f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 12.dp())
        })

        root.addView(TextView(this).apply {
            text = "📋 لصق رابط من الحافظة"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, 12.dp(), 0, 12.dp())
            background = GradientDrawable().apply { cornerRadius = 24f; setColor(blue) }
            setOnClickListener { pasteFromClipboard() }
        })

        chips = LinearLayout(this).apply { setPadding(0, 12.dp(), 0, 12.dp()) }
        root.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
        })

        empty = TextView(this).apply {
            text = "لا توجد روابط بعد.\nاستعمل الإشعار أو زر المشاركة."
            gravity = Gravity.CENTER
            setPadding(0, 40.dp(), 0, 0)
        }
        root.addView(empty)

        adapter = Adapter()
        root.addView(RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            this.adapter = this@MainActivity.adapter
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startLinkService()
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun startLinkService() {
        Notifier.ensureChannel(this)
        try { LinkService.start(this) } catch (_: Exception) { Notifier.update(this, null) }
    }

    private fun refresh() {
        val counts = db.sourceCounts()
        if (filter != null && counts.none { it.first == filter }) filter = null

        items.clear()
        items.addAll(db.all(filter))
        adapter.notifyDataSetChanged()
        empty.visibility = if (db.count() == 0) View.VISIBLE else View.GONE

        chips.removeAllViews()
        chips.addView(chip("الكل (${db.count()})", filter == null) { filter = null; refresh() })
        for ((s, c) in counts) {
            chips.addView(chip("$s ($c)", filter == s) { filter = s; refresh() })
        }
    }

    private fun chip(label: String, selected: Boolean, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            setPadding(14.dp(), 8.dp(), 14.dp(), 8.dp())
            if (selected) setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = 60f
                setColor(if (selected) blue else 0x22888888)
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(4.dp(), 0, 4.dp(), 0) }
            setOnClickListener { onClick() }
        }

    private fun pasteFromClipboard() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        val url = SourceDetector.extract(text)
        if (url == null) {
            Toast.makeText(this, "لا يوجد رابط في الحافظة", Toast.LENGTH_SHORT).show()
            return
        }
        val added = db.add(url)
        Toast.makeText(this, if (added) "تم الحفظ ✓" else "محفوظ مسبقاً", Toast.LENGTH_SHORT).show()
        Notifier.update(this, null)
        refresh()
    }

    private fun showMenu(l: Link) {
        AlertDialog.Builder(this)
            .setTitle(l.source)
            .setItems(arrayOf("نسخ الرابط", "مشاركة", "حذف")) { _, which ->
                when (which) {
                    0 -> {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("link", l.url))
                        Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show()
                    }
                    1 -> startActivity(Intent.createChooser(
                        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, l.url), null))
                    2 -> { db.delete(l.id); Notifier.update(this, null); refresh() }
                }
            }.show()
    }

    inner class Adapter : RecyclerView.Adapter<VH>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val box = LinearLayout(parent.context).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(16.dp(), 12.dp(), 16.dp(), 12.dp())
                background = GradientDrawable().apply { cornerRadius = 24f; setColor(0x14888888) }
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 8.dp()) }
            }
            val src = TextView(parent.context).apply {
                setTextColor(blue)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            val url = TextView(parent.context).apply {
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                textDirection = View.TEXT_DIRECTION_LTR
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
            }
            box.addView(src)
            box.addView(url)
            return VH(box, src, url)
        }

        override fun getItemCount() = items.size

        override fun onBindViewHolder(h: VH, position: Int) {
            val l = items[position]
            h.src.text = l.source
            h.url.text = l.url
            h.box.setOnClickListener {
                try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(l.url))) }
                catch (_: Exception) { Toast.makeText(this@MainActivity, "تعذّر فتح الرابط", Toast.LENGTH_SHORT).show() }
            }
            h.box.setOnLongClickListener { showMenu(l); true }
        }
    }
}
