package com.hanoibus.app.data.repository

import com.hanoibus.app.data.local.dao.NotificationDao
import com.hanoibus.app.data.local.entity.NotificationEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class NotificationRepository(
    private val notificationDao: NotificationDao
) {
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>> =
        notificationDao.observeByUserId(userId)

    fun observeUnreadCount(userId: String): Flow<Int> =
        notificationDao.observeUnreadCount(userId)

    suspend fun addNotification(
        userId: String,
        category: String,
        title: String,
        body: String
    ): NotificationEntity {
        val notification = NotificationEntity(
            notifId = "notif_${UUID.randomUUID()}",
            userId = userId,
            category = category,
            title = title,
            body = body,
            isRead = false,
            createdAt = System.currentTimeMillis()
        )
        notificationDao.insert(notification)
        return notification
    }

    suspend fun markAsRead(notifId: String) = notificationDao.markAsRead(notifId)

    suspend fun markAllAsRead(userId: String) = notificationDao.markAllAsRead(userId)
}
