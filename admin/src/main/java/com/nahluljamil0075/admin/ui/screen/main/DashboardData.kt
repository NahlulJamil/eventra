package com.nahluljamil0075.admin.ui.screen.main

data class DashboardStats(
    val approvedEvents: Int,
    val ongoingEvents: Int,
    val finishedEvents: Int,
    val students: Int,
    val activeCommittees: Int,
    val finishedCommittees: Int
)