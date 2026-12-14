package com.roomify.app.data.remote.dto.landlord

data class LandlordPhoneContactSettingsResponse(
    val allowPhoneContact: Boolean
)

data class LandlordPhoneContactSettingsRequest(
    val allowPhoneContact: Boolean
)
