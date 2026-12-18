package com.hanoibus.app.data.local

import android.content.Context
import androidx.room.withTransaction
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.hanoibus.app.data.local.entity.NotificationEntity
import com.hanoibus.app.data.local.entity.RouteEntity
import com.hanoibus.app.data.local.entity.RoutePolylineEntity
import com.hanoibus.app.data.local.entity.RouteStopEntity
import com.hanoibus.app.data.local.entity.StopEntity
import com.hanoibus.app.data.local.entity.TransactionEntity
import com.hanoibus.app.data.local.entity.TransitCardEntity
import com.hanoibus.app.data.local.entity.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DatabaseSeeder(
    private val context: Context,
    private val database: HanoiBusDatabase,
    private val gson: Gson = Gson()
) {
    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        if (database.routeDao().count() > 0) return@withContext

        val jsonText = context.assets.open(SEED_ASSET_FILE)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

        seedFromJson(jsonText)
    }

    suspend fun seedFromJson(jsonText: String) = withContext(Dispatchers.IO) {
        if (database.routeDao().count() > 0) return@withContext

        val payload = gson.fromJson(jsonText, SeedPayload::class.java)
        val now = System.currentTimeMillis()

        val routes = payload.routes.map {
            RouteEntity(
                routeId = it.routeId,
                code = it.code,
                name = it.name,
                fareVnd = it.fareVnd,
                operatingHours = it.operatingHours,
                frequencyMin = it.frequencyMin,
                status = it.status
            )
        }
        val stops = payload.stops.map {
            StopEntity(
                stopId = it.stopId,
                name = it.name,
                address = it.address,
                lat = it.lat,
                lng = it.lng
            )
        }
        val routeStops = payload.routeStops.map {
            RouteStopEntity(
                id = it.id,
                routeId = it.routeId,
                directionId = it.directionId,
                stopId = it.stopId,
                stopSequence = it.stopSequence,
                estMinutesFromStart = it.estMinutesFromStart,
                estKmFromStart = it.estKmFromStart
            )
        }
        val polylines = payload.routePolylines.map {
            RoutePolylineEntity(
                id = it.id,
                routeId = it.routeId,
                directionId = it.directionId,
                pointsJson = gson.toJson(it.points)
            )
        }

        database.withTransaction {
            if (database.routeDao().count() > 0) return@withTransaction

            database.routeDao().insertAll(routes)
            database.stopDao().insertAll(stops)
            database.routeStopDao().insertAll(routeStops)
            database.routePolylineDao().insertAll(polylines)

            payload.demoUser?.let { u ->
                database.userDao().insertIgnore(
                    UserEntity(
                        userId = u.userId,
                        fullName = u.fullName,
                        emailOrPhone = u.emailOrPhone,
                        passwordHash = u.passwordHash,
                        createdAt = now
                    )
                )
            }
            payload.demoCard?.let { c ->
                database.transitCardDao().insertIgnore(
                    TransitCardEntity(
                        cardId = c.cardId,
                        userId = c.userId,
                        cardNumber = c.cardNumber,
                        balanceVnd = c.balanceVnd,
                        status = c.status,
                        updatedAt = now
                    )
                )
            }
            if (payload.demoTransactions.isNotEmpty()) {
                database.transactionDao().insertAllIgnore(
                    payload.demoTransactions.mapIndexed { idx, tx ->
                        TransactionEntity(
                            txId = tx.txId,
                            cardId = tx.cardId,
                            type = tx.type,
                            amountVnd = tx.amountVnd,
                            status = tx.status,
                            description = tx.description,
                            createdAt = now - (payload.demoTransactions.size - idx) * 60_000L
                        )
                    }
                )
            }
            if (payload.demoNotifications.isNotEmpty()) {
                database.notificationDao().insertAllIgnore(
                    payload.demoNotifications.mapIndexed { idx, n ->
                        NotificationEntity(
                            notifId = n.notifId,
                            userId = n.userId,
                            category = n.category,
                            title = n.title,
                            body = n.body,
                            isRead = n.isRead,
                            createdAt = now - idx * 120_000L
                        )
                    }
                )
            }
        }
    }

    private data class SeedPayload(
        val routes: List<SeedRoute> = emptyList(),
        val stops: List<SeedStop> = emptyList(),
        @SerializedName("route_stops") val routeStops: List<SeedRouteStop> = emptyList(),
        @SerializedName("route_polylines") val routePolylines: List<SeedPolyline> = emptyList(),
        @SerializedName("demo_user") val demoUser: SeedUser? = null,
        @SerializedName("demo_card") val demoCard: SeedCard? = null,
        @SerializedName("demo_transactions") val demoTransactions: List<SeedTransaction> = emptyList(),
        @SerializedName("demo_notifications") val demoNotifications: List<SeedNotification> = emptyList()
    )

    private data class SeedRoute(
        @SerializedName("route_id") val routeId: String,
        val code: String,
        val name: String,
        @SerializedName("fare_vnd") val fareVnd: Int,
        @SerializedName("operating_hours") val operatingHours: String,
        @SerializedName("frequency_min") val frequencyMin: Int,
        val status: String
    )

    private data class SeedStop(
        @SerializedName("stop_id") val stopId: String,
        val name: String,
        val address: String,
        val lat: Double,
        val lng: Double
    )

    private data class SeedRouteStop(
        val id: String,
        @SerializedName("route_id") val routeId: String,
        @SerializedName("direction_id") val directionId: Int,
        @SerializedName("stop_id") val stopId: String,
        @SerializedName("stop_sequence") val stopSequence: Int,
        @SerializedName("est_minutes_from_start") val estMinutesFromStart: Int,
        @SerializedName("est_km_from_start") val estKmFromStart: Float
    )

    private data class SeedPolyline(
        val id: String,
        @SerializedName("route_id") val routeId: String,
        @SerializedName("direction_id") val directionId: Int,
        val points: List<List<Double>>
    )

    private data class SeedUser(
        @SerializedName("user_id") val userId: String,
        @SerializedName("full_name") val fullName: String,
        @SerializedName("email_or_phone") val emailOrPhone: String,
        @SerializedName("password_hash") val passwordHash: String
    )

    private data class SeedCard(
        @SerializedName("card_id") val cardId: String,
        @SerializedName("user_id") val userId: String,
        @SerializedName("card_number") val cardNumber: String,
        @SerializedName("balance_vnd") val balanceVnd: Int,
        val status: String
    )

    private data class SeedTransaction(
        @SerializedName("tx_id") val txId: String,
        @SerializedName("card_id") val cardId: String,
        val type: String,
        @SerializedName("amount_vnd") val amountVnd: Int,
        val status: String,
        val description: String
    )

    private data class SeedNotification(
        @SerializedName("notif_id") val notifId: String,
        @SerializedName("user_id") val userId: String,
        val category: String,
        val title: String,
        val body: String,
        @SerializedName("is_read") val isRead: Boolean
    )

    companion object {
        const val SEED_ASSET_FILE = "seed_data.json"
    }
}
