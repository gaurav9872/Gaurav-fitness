package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.KmSplit
import com.example.model.RestDayLog
import com.example.model.RoutePoint
import com.example.model.RunSession
import com.example.model.WaterLog
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "run_sessions")
data class RunSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationMillis: Long,
    val distanceMeters: Double,
    val avgPaceSecPerKm: Double,
    val avgSpeedKmh: Double,
    val maxSpeedKmh: Double,
    val caloriesBurned: Double,
    val routePointsJson: String,
    val splitsJson: String,
    val notes: String = "",
    val elevationGainMeters: Double = 0.0,
    val elevationLossMeters: Double = 0.0
) {
    fun toDomain(): RunSession = RunSession(
        id = id,
        startTimeMillis = startTimeMillis,
        endTimeMillis = endTimeMillis,
        durationMillis = durationMillis,
        distanceMeters = distanceMeters,
        avgPaceSecPerKm = avgPaceSecPerKm,
        avgSpeedKmh = avgSpeedKmh,
        maxSpeedKmh = maxSpeedKmh,
        caloriesBurned = caloriesBurned,
        routePoints = RouteJsonCodec.decodeRoutePoints(routePointsJson),
        splits = RouteJsonCodec.decodeSplits(splitsJson),
        notes = notes,
        elevationGainMeters = elevationGainMeters,
        elevationLossMeters = elevationLossMeters
    )

    companion object {
        fun fromDomain(session: RunSession): RunSessionEntity = RunSessionEntity(
            id = session.id,
            startTimeMillis = session.startTimeMillis,
            endTimeMillis = session.endTimeMillis,
            durationMillis = session.durationMillis,
            distanceMeters = session.distanceMeters,
            avgPaceSecPerKm = session.avgPaceSecPerKm,
            avgSpeedKmh = session.avgSpeedKmh,
            maxSpeedKmh = session.maxSpeedKmh,
            caloriesBurned = session.caloriesBurned,
            routePointsJson = RouteJsonCodec.encodeRoutePoints(session.routePoints),
            splitsJson = RouteJsonCodec.encodeSplits(session.splits),
            notes = session.notes,
            elevationGainMeters = session.elevationGainMeters,
            elevationLossMeters = session.elevationLossMeters
        )
    }
}

@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val amountMl: Int,
    val timestampMillis: Long
) {
    fun toDomain(): WaterLog = WaterLog(
        id = id,
        dateKey = dateKey,
        amountMl = amountMl,
        timestampMillis = timestampMillis
    )
}

@Entity(tableName = "rest_days")
data class RestDayEntity(
    @PrimaryKey val dateKey: String,
    val note: String = "Scheduled Rest Day",
    val timestampMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): RestDayLog = RestDayLog(
        dateKey = dateKey,
        note = note,
        timestampMillis = timestampMillis
    )
}

object RouteJsonCodec {

    fun encodeRoutePoints(points: List<RoutePoint>): String {
        val arr = JSONArray()
        for (p in points) {
            val obj = JSONObject()
            obj.put("lat", p.latitude)
            obj.put("lng", p.longitude)
            obj.put("t", p.timestampMillis)
            obj.put("alt", p.altitudeMeters)
            obj.put("spd", p.speedMps.toDouble())
            obj.put("acc", p.accuracyMeters.toDouble())
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeRoutePoints(json: String): List<RoutePoint> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val result = ArrayList<RoutePoint>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    RoutePoint(
                        latitude = obj.optDouble("lat", 0.0),
                        longitude = obj.optDouble("lng", 0.0),
                        timestampMillis = obj.optLong("t", 0L),
                        altitudeMeters = obj.optDouble("alt", 0.0),
                        speedMps = obj.optDouble("spd", 0.0).toFloat(),
                        accuracyMeters = obj.optDouble("acc", 0.0).toFloat()
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeSplits(splits: List<KmSplit>): String {
        val arr = JSONArray()
        for (s in splits) {
            val obj = JSONObject()
            obj.put("km", s.kmIndex)
            obj.put("sd", s.splitDurationMillis)
            obj.put("cd", s.cumulativeDurationMillis)
            obj.put("p", s.paceSecondsPerKm)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeSplits(json: String): List<KmSplit> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val result = ArrayList<KmSplit>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    KmSplit(
                        kmIndex = obj.optInt("km", i + 1),
                        splitDurationMillis = obj.optLong("sd", 0L),
                        cumulativeDurationMillis = obj.optLong("cd", 0L),
                        paceSecondsPerKm = obj.optDouble("p", 0.0)
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}
