package com.nahluljamil0075.admin.service

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.nahluljamil0075.admin.util.AdminNotificationHelper

class AdminFcmService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Pengajuan Event Baru! 📋"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Ada pengajuan event baru yang membutuhkan verifikasi."
        val pengajuanId = message.data["pengajuanId"]
            ?: message.data["eventId"]
            ?: ""

        AdminNotificationHelper.showNewSubmissionNotification(
            context = applicationContext,
            title = title,
            applicantName = body,
            pengajuanId = pengajuanId
        )
    }
}
