package com.roomify.app.data.remote.dto.rooms

import com.google.gson.annotations.SerializedName

data class LandlordContactResponse(
    @SerializedName("phone")
    val phone: String? = null
)
