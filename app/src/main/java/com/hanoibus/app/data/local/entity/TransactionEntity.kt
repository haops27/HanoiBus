package com.hanoibus.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = TransitCardEntity::class,
            parentColumns = ["card_id"],
            childColumns = ["card_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["card_id", "created_at"])]
)
data class TransactionEntity(
    @PrimaryKey
    @ColumnInfo(name = "tx_id")
    val txId: String,
    @ColumnInfo(name = "card_id")
    val cardId: String,
    @ColumnInfo(name = "type")
    val type: String,
    @ColumnInfo(name = "amount_vnd")
    val amountVnd: Int,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "description")
    val description: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
) {
    companion object {
        const val TYPE_TOP_UP = "TOP_UP"
        const val TYPE_TICKET = "TICKET"
        const val TYPE_INIT = "INIT"

        const val STATUS_SUCCESS = "SUCCESS"
        const val STATUS_CANCELLED = "CANCELLED"
        const val STATUS_FAILED = "FAILED"
    }
}
