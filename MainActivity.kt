package br.live

import android.Manifest
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.*

class MainActivity : ComponentActivity() {
  override fun onCreate(s: Bundle?) {
    super.onCreate(s)
    val prefs = getSharedPreferences("cfg", MODE_PRIVATE)
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 120, 40, 40) }
    fun field(key: String, label: String, def: String) = EditText(this).apply {
      hint = label; setText(prefs.getString(key, def))
      box.addView(TextView(context).apply { text = label }); box.addView(this)
    }
    val url = field("url", "URL RTMP (servidor ou plataforma/chave)", "")
    val video = field("video", "Vídeo (kbps)", "4500")
    val fps = field("fps", "FPS", "30")
    val audio = field("audio", "Áudio (kbps)", "128")
    val vertical = CheckBox(this).apply { text = "Vertical (9:16)"; isChecked = true }
    val cam = CheckBox(this).apply { text = "Câmera frontal"; isChecked = true }
    box.addView(vertical); box.addView(cam)

    val capture = registerForActivityResult(StartActivityForResult()) { r ->
      val data = r.data ?: return@registerForActivityResult
      startForegroundService(Intent(this, LiveService::class.java)
        .putExtra("code", r.resultCode).putExtra("data", data)
        .putExtra("url", url.text.toString().trim())
        .putExtra("video", video.text.toString().toIntOrNull() ?: 4500)
        .putExtra("fps", fps.text.toString().toIntOrNull() ?: 30)
        .putExtra("audio", audio.text.toString().toIntOrNull() ?: 128)
        .putExtra("vertical", vertical.isChecked).putExtra("cam", cam.isChecked))
    }
    val perms = registerForActivityResult(RequestMultiplePermissions()) {
      if (checkSelfPermission(Manifest.permission.CAMERA) != 0 || checkSelfPermission(Manifest.permission.RECORD_AUDIO) != 0)
        Toast.makeText(this, "Permita câmera e microfone", Toast.LENGTH_LONG).show()
      else if (cam.isChecked && !Settings.canDrawOverlays(this))
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
      else capture.launch(getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent())
    }
    box.addView(Button(this).apply { text = "Iniciar live"; setOnClickListener {
      if (!url.text.startsWith("rtmp")) { url.error = "Informe uma URL rtmp:// ou rtmps://"; return@setOnClickListener }
      prefs.edit().putString("url", url.text.toString()).putString("video", video.text.toString())
        .putString("fps", fps.text.toString()).putString("audio", audio.text.toString()).apply()
      perms.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS))
    } })
    box.addView(Button(this).apply { text = "Parar"; setOnClickListener { stopService(Intent(context, LiveService::class.java)) } })
    setContentView(ScrollView(this).apply { addView(box) })
  }
}
