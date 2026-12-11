package com.rexinsta.android.core.profile

import android.content.Context
import org.json.JSONObject
import java.io.File

/**
 * Local Profile Visit Log & Change History (bio/name/PFP snapshots) for RexInsta.
 */
object ProfileVisitStore {
    data class VisitRecord(val username: String, val visitCount: Int, val lastVisitMs: Long)

    private fun storeFile(context: Context): File = File(context.filesDir, "rex_profile_visits.json")

    fun recordVisit(context: Context, username: String) {
        if (username.isBlank()) return
        val f = storeFile(context)
        val root = if (f.exists()) try { JSONObject(f.readText()) } catch (_: Throwable) { JSONObject() } else JSONObject()
        val prev = root.optJSONObject(username)
        val count = (prev?.optInt("count", 0) ?: 0) + 1
        root.put(username, JSONObject().put("count", count).put("lastVisitMs", System.currentTimeMillis()))
        f.writeText(root.toString())
    }

    fun getVisitCount(context: Context, username: String): Int {
        val f = storeFile(context)
        if (!f.exists()) return 0
        return try {
            JSONObject(f.readText()).optJSONObject(username)?.optInt("count", 0) ?: 0
        } catch (_: Throwable) {
            0
        }
    }

    fun listVisits(context: Context): List<VisitRecord> {
        val f = storeFile(context)
        if (!f.exists()) return emptyList()
        return try {
            val root = JSONObject(f.readText())
            val res = mutableListOf<VisitRecord>()
            val it = root.keys()
            while (it.hasNext()) {
                val u = it.next()
                val o = root.getJSONObject(u)
                res.add(VisitRecord(u, o.optInt("count", 0), o.optLong("lastVisitMs", 0L)))
            }
            res.sortedByDescending { it.lastVisitMs }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
