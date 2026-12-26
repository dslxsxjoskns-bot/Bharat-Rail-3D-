package com.example.game.data

import android.content.Context
import androidx.core.content.edit

/**
 * Lightweight local key-value store for user preferences and best scores.
 */
class GamePreferencesRepository(context: Context) {
  private val prefs = context.getSharedPreferences("bharat_rail_prefs", Context.MODE_PRIVATE)

  fun getBestScore(): Int = prefs.getInt(KEY_BEST_SCORE, 0)

  fun saveBestScore(score: Int): Int {
    val current = getBestScore()
    val best = maxOf(current, score)
    if (best > current) {
      prefs.edit { putInt(KEY_BEST_SCORE, best) }
    }
    return best
  }

  fun isMuted(): Boolean = prefs.getBoolean(KEY_MUTED, false)

  fun setMuted(muted: Boolean) {
    prefs.edit { putBoolean(KEY_MUTED, muted) }
  }

  fun getSelectedLocoId(): String = prefs.getString(KEY_LOCO, "wap7") ?: "wap7"

  fun setSelectedLocoId(id: String) {
    prefs.edit { putString(KEY_LOCO, id) }
  }

  fun getCompletedRoutes(): Set<String> =
    prefs.getStringSet(KEY_COMPLETED_ROUTES, emptySet())?.toSet() ?: emptySet()

  fun markRouteCompleted(routeId: String) {
    val next = getCompletedRoutes().toMutableSet().apply { add(routeId) }
    prefs.edit { putStringSet(KEY_COMPLETED_ROUTES, next) }
  }

  companion object {
    private const val KEY_BEST_SCORE = "best_score"
    private const val KEY_MUTED = "muted"
    private const val KEY_LOCO = "selected_loco"
    private const val KEY_COMPLETED_ROUTES = "completed_routes"
  }
}
