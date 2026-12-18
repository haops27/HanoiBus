package com.hanoibus.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["user_id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id", "created_at"])]
)
data class NotificationEntity(
    @PrimaryKey
    @ColumnInfo(name = "notif_id")
    val notifId: String,
    @ColumnInfo(name = "user_id")
    val userId: String,
    @ColumnInfo(name = "category")
    val category: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "body")
    val body: String,
    @ColumnInfo(name = "is_read")
    val isRead: Boolean,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
) {
    companion object {
        const val CATEGORY_ARRIVING = "ARRIVING"
        const val CATEGORY_TRANSFER = "TRANSFER"
        const val CATEGORY_TRAFFIC = "TRAFFIC"
    }
}
