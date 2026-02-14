package com.example.privypoc.data.remote

import com.example.privypoc.data.remote.dto.AccountDetailsResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

interface ApiService {

    @GET("api/v1/enforcer/users/me")
    suspend fun getAccountDetails(
        @Header("Authorization") authorization: String
    ): Response<AccountDetailsResponse>

    companion object {
        const val BASE_URL = "https://enforcer-v2-dev.instruxi.dev/"
    }
}
