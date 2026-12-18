package com.example.nativefeatures

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class ConnectivityMonitor(context: Context) {
  private val cm =
    context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
  val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

  private val callback =
    object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        _isOnline.value = true
      }

      override fun onLost(network: Network) {
        _isOnline.value = checkCurrentConnectivity()
      }

      override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
        _isOnline.value =
          caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
      }
    }

  init {
    runCatching {
      val req =
        NetworkRequest.Builder()
          .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
          .build()
      cm.registerNetworkCallback(req, callback)
    }
  }

  private fun checkCurrentConnectivity(): Boolean {
    return runCatching {
      val active = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(active) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
  }
}

class HapticEngine(context: Context) {
  private val appContext = context.applicationContext
  private val vibrator: Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val mgr = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      mgr?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

  @Volatile var enabled: Boolean = true

  fun tap() = pulse(18L, 70)

  fun encounter() = pulsePattern(longArrayOf(0, 45, 45, 70))

  fun hit(superEffective: Boolean = false) {
    if (superEffective) pulsePattern(longArrayOf(0, 60, 35, 95)) else pulse(38L, 140)
  }

  fun ballShake() = pulse(26L, 95)

  fun captureSuccess() = pulsePattern(longArrayOf(0, 45, 40, 45, 40, 120))

  fun evolve() = pulsePattern(longArrayOf(0, 50, 50, 75, 50, 140))

  private fun pulse(durationMs: Long, amplitude: Int) {
    if (!enabled) return
    val vib = vibrator ?: return
    if (!vib.hasVibrator()) return
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(durationMs)
      }
    }
  }

  private fun pulsePattern(timings: LongArray) {
    if (!enabled) return
    val vib = vibrator ?: return
    if (!vib.hasVibrator()) return
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vib.vibrate(VibrationEffect.createWaveform(timings, -1))
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(timings, -1)
      }
    }
  }
}

/** Lightweight native Android chiptune synthesizer using AudioTrack (no external audio assets required). */
class SoundEngine {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var bgmJob: Job? = null

  @Volatile var bgmEnabled: Boolean = true
  @Volatile var sfxEnabled: Boolean = true
  @Volatile var volume: Float = 0.65f
  @Volatile private var isAppForeground: Boolean = true
  @Volatile private var isBattleMode: Boolean = false

  fun updateSettings(bgm: Boolean, sfx: Boolean, vol: Float) {
    bgmEnabled = bgm
    sfxEnabled = sfx
    volume = vol.coerceIn(0f, 1f)
    if (!bgm || !isAppForeground || volume <= 0.005f) {
      stopBgm()
    } else if (bgmJob == null || bgmJob?.isActive != true) {
      startBgm()
    }
  }

  fun setBattleMode(inBattle: Boolean) {
    isBattleMode = inBattle
  }

  fun onAppResume() {
    isAppForeground = true
    if (bgmEnabled && volume > 0.005f) startBgm()
  }

  fun onAppPause() {
    isAppForeground = false
    stopBgm()
  }

  private fun startBgm() {
    if (!bgmEnabled || !isAppForeground || volume <= 0.005f) return
    if (bgmJob?.isActive == true) return
    bgmJob =
      scope.launch {
        val exploreNotes = doubleArrayOf(261.63, 329.63, 392.00, 523.25, 392.00, 329.63, 293.66, 349.23)
        val battleNotes = doubleArrayOf(329.63, 392.00, 440.00, 493.88, 440.00, 392.00, 349.23, 392.00)
        var step = 0
        while (isActive && bgmEnabled && isAppForeground && volume > 0.005f) {
          val notes = if (isBattleMode) battleNotes else exploreNotes
          val freq = notes[step % notes.size]
          val durMs = if (isBattleMode) 175 else 280
          playTone(freq = freq, durationMs = durMs, gain = volume * 0.12f, square = isBattleMode)
          step++
          delay(if (isBattleMode) 35L else 85L)
        }
      }
  }

  private fun stopBgm() {
    bgmJob?.cancel()
    bgmJob = null
  }

  fun playStep() {
    if (!sfxEnabled || volume <= 0.005f) return
    scope.launch { playTone(165.0, 45, volume * 0.14f, square = false) }
  }

  fun playEncounter() {
    if (!sfxEnabled || volume <= 0.005f) return
    scope.launch {
      playTone(440.0, 80, volume * 0.25f, square = true)
      playTone(554.37, 80, volume * 0.25f, square = true)
      playTone(659.25, 140, volume * 0.28f, square = true)
    }
  }

  fun playAttack(superEffective: Boolean = false) {
    if (!sfxEnabled || volume <= 0.005f) return
    scope.launch {
      playTone(if (superEffective) 587.33 else 340.0, 90, volume * 0.26f, square = true)
      if (superEffective) playTone(880.0, 110, volume * 0.25f, square = true)
    }
  }

  fun playHeal() {
    if (!sfxEnabled || volume <= 0.005f) return
    scope.launch {
      playTone(523.25, 100, volume * 0.22f, square = false)
      playTone(659.25, 100, volume * 0.22f, square = false)
      playTone(783.99, 180, volume * 0.24f, square = false)
    }
  }

  fun playCaptureSuccess() {
    if (!sfxEnabled || volume <= 0.005f) return
    scope.launch {
      val freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
      for (i in freqs.indices) {
        playTone(freqs[i], 110, volume * 0.26f, square = false)
      }
    }
  }

  private suspend fun playTone(freq: Double, durationMs: Int, gain: Float, square: Boolean) {
    if (gain <= 0.005f) return
    var track: AudioTrack? = null
    try {
      val sampleRate = 22050
      val numSamples = (durationMs * sampleRate) / 1000
      if (numSamples <= 0) return
      val buffer = ShortArray(numSamples)
      val scale = gain * Short.MAX_VALUE
      val invSamples = 1.0 / numSamples.toDouble()
      val twoPiFreqOverRate = 2.0 * PI * freq / sampleRate
      for (i in 0 until numSamples) {
        val env = 1.0 - (i.toDouble() * invSamples) * 0.7
        val angle = twoPiFreqOverRate * i
        val sine = sin(angle)
        val wave = if (square) (if (sine >= 0.0) 0.65 else -0.65) else sine
        buffer[i] =
          (wave * env * scale)
            .toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
      }
      val minBuf =
        AudioTrack.getMinBufferSize(
          sampleRate,
          AudioFormat.CHANNEL_OUT_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
      val builtTrack =
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(maxOf(minBuf, buffer.size * 2))
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
      track = builtTrack
      builtTrack.write(buffer, 0, buffer.size)
      builtTrack.play()
      delay(durationMs.toLong() + 10L)
    } catch (e: kotlinx.coroutines.CancellationException) {
      throw e
    } catch (_: Exception) {
      // Ignore unavailable audio hardware in headless environments
    } finally {
      track?.let {
        runCatching { it.stop() }
        runCatching { it.release() }
      }
    }
  }
}

class AchievementNotifier(context: Context) {
  private val context: Context = context.applicationContext

  companion object {
    const val CHANNEL_ID = "pokerealm_achievements"
  }

  init {
    createChannel()
  }

  private fun createChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      runCatching {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            "PokéRealm Achievements",
            NotificationManager.IMPORTANCE_DEFAULT,
          ).apply {
            description = "Notifies you when you unlock trainer milestones and badges."
          }
        mgr?.createNotificationChannel(channel)
      }
    }
  }

  fun notifyAchievement(title: String, message: String, enabled: Boolean) {
    if (!enabled) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }
    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        0,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentTitle("Achievement Unlocked: $title")
        .setContentText(message)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(title.hashCode(), notification)
    }
  }
}

object ShareHelper {
  fun shareText(context: Context, subject: String, text: String) {
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
      }
    val chooser = Intent.createChooser(intent, "Share via")
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
  }
}
