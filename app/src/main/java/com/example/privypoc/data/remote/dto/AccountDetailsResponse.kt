package com.example.privypoc.data.remote.dto

import com.google.gson.annotations.SerializedName

data class AccountDetailsResponse(
    @SerializedName("data")
    val data: AccountData?,
    @SerializedName("message")
    val message: String?,
    @SerializedName("status")
    val status: String?
)

data class AccountData(
    @SerializedName("id")
    val id: String?,
    @SerializedName("email")
    val email: String?,
    @SerializedName("username")
    val username: String?,
    @SerializedName("createdAt")
    val createdAt: String?,
    // Add more fields as per actual API response
)
