package com.example.myapplication.data

import com.google.gson.annotations.SerializedName

data class QrCodeData(
    val publicKey: String = "",
    val name: String = "",
    val url: String = "",
    val ability: RobotAbility = RobotAbility(),
    val permission: RobotPermission = RobotPermission()
)

data class RobotAbility(
    val robotForm: String = "",
    val robotAbility: List<String> = emptyList()
)

data class RobotPermission(
    @SerializedName("DiscoveredorNot")
    val discoveredOrNot: Boolean = false,
    @SerializedName("InvitationAllowed")
    val invitationAllowed: Boolean = false,
    @SerializedName("PickupAllowed")
    val pickupAllowed: Boolean = false
)

data class TaskStatus(
    val tasks: List<String> = emptyList(),
    val currentTask: String = ""
)

data class ChatMessage(
    val content: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)
