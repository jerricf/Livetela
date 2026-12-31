package br.live

import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.media.projection.MediaProjectionManager
import android.view.*
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleService
import com.pedro.common.ConnectChecker
import com.pedro.library.generic.GenericStream
import com.pedro.library.util.sources.audio.MicrophoneSource
import com.pedro.library.util.sources.video.NoVideoSource
import com.pedro.library.util.sources.video.ScreenSource

class LiveService : LifecycleService(), ConnectChecker {
  private var stream: GenericStream? = null
  private var overlay: View? = null

  override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
    super.onStartCommand(i, flags, id)
    if (i == null || stream != null) return START_NOT_STICKY
    getSystemService(NotificationManager::class.java)
      .createNotificationChannel(NotificationChannel("live", "Live", NotificationManager.IMPORTANCE_LOW))
    // Android 14+: o serviço precisa estar em primeiro plano ANTES de obter a projeção
    startForeground(1, Notification.Builder(this, "live").setContentTitle("Transmitindo")
      .setSmallIcon(android.R.drawable.presence_video_online).build())
    val projection = getSystemService(MediaProjectionManager::class.java)
      .getMediaProjection(i.getIntExtra("code", 0), i.getParcelableExtra<Intent>("data")!!)!!
    val s = GenericStream(this, this, NoVideoSource(), MicrophoneSource())
    stream = s
    val ok = s.prepareVideo(1920, 1080, i.getIntExtra("video", 4500) * 1000, fps = i.getIntExtra("fps", 30),
      rotation = if (i.getBooleanExtra("vertical", true)) 90 else 0) &&
      s.prepareAudio(48000, true, i.getIntExtra("audio", 128) * 1000)
    if (!ok) { fail("Configuração não suportada neste aparelho"); return START_NOT_STICKY }
    s.getGlInterface().setForceRender(true, 15) // mantém quadros com a tela parada
    s.changeVideoSource(ScreenSource(this, projection))
    s.getStreamClient().setReTries(10)
    s.startStream(i.getStringExtra("url")!!)
    if (i.getBooleanExtra("cam", false)) showCamera()
    return START_NOT_STICKY
  }

  // Janela flutuante: aparece na tela, logo entra na captura
  private fun showCamera() {
    val wm = getSystemService(WindowManager::class.java)
    val view = PreviewView(this).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
    val side = (resources.displayMetrics.density * 130).toInt()
    val p = WindowManager.LayoutParams(side, side, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
      PixelFormat.TRANSLUCENT)
    var dx = 0f; var dy = 0f
    view.setOnTouchListener { _, e ->
      if (e.action == MotionEvent.ACTION_DOWN) { dx = p.x - e.rawX; dy = p.y - e.rawY }
      if (e.action == MotionEvent.ACTION_MOVE) { p.x = (e.rawX + dx).toInt(); p.y = (e.rawY + dy).toInt(); wm.updateViewLayout(view, p) }
      true
    }
    wm.addView(view, p); overlay = view
    val future = ProcessCameraProvider.getInstance(this)
    future.addListener({
      if (overlay == null) return@addListener
      val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
      future.get().bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, preview)
    }, mainExecutor)
  }

  private fun toast(m: String) = mainExecutor.execute { Toast.makeText(this, m, Toast.LENGTH_LONG).show() }
  private fun fail(m: String) { toast(m); stopSelf() }
  override fun onConnectionStarted(url: String) {}
  override fun onConnectionSuccess() { toast("Conectado") }
  override fun onConnectionFailed(reason: String) {
    if (stream?.getStreamClient()?.reTry(5000, reason) != true) mainExecutor.execute { fail("Falha na conexão") }
  }
  override fun onDisconnect() {}
  override fun onAuthError() { mainExecutor.execute { fail("Erro de autenticação") } }
  override fun onAuthSuccess() {}

  override fun onDestroy() {
    overlay?.let { getSystemService(WindowManager::class.java).removeView(it) }; overlay = null
    stream?.let { if (it.isStreaming) it.stopStream(); it.release() }; stream = null
    super.onDestroy()
  }
}
