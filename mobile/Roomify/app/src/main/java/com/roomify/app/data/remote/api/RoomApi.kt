package com.roomify.app.data.remote.api

import com.roomify.app.data.remote.dto.common.PagedResponse
import com.roomify.app.data.remote.dto.rooms.RoomCardResponse

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

import java.math.BigDecimal
import com.roomify.app.data.remote.dto.rooms.RoomDetailResponse
import retrofit2.http.Path

interface RoomApi {

    @GET("api/rooms")
    suspend fun searchRooms(

        @Query("Keyword")
        keyword: String? = null,

        @Query("ProvinceId")
        provinceId: Int? = null,

        @Query("WardId")
        wardId: Int? = null,

        @Query("PropertyTypeId")
        propertyTypeId: Int? = null,

        @Query("MinPrice")
        minPrice: Long? = null,

        @Query("MaxPrice")
        maxPrice: Long? = null,

        @Query("MinArea")
        minArea: BigDecimal? = null,

        @Query("MaxArea")
        maxArea: BigDecimal? = null,

        @Query("AmenityIds")
        amenityIds: List<Int>? = null,

        @Query("AvailabilityStatus")
        availabilityStatus: String? = null,

        @Query("SortBy")
        sortBy: String = "newest",

        @Query("Page")
        page: Int = 1,

        @Query("PageSize")
        pageSize: Int = 6,

        @Query("UniversityId")
        universityId: Long? = null,

        @Query("RadiusKm")
        radiusKm: Double? = null,

        @Query("Latitude")
        latitude: Double? = null,

        @Query("Longitude")
        longitude: Double? = null



    ): Response<PagedResponse<RoomCardResponse>>

    @GET("api/rooms/{roomId}")
    suspend fun getRoomDetail(
        @Path("roomId")
        roomId: Long
    ): Response<RoomDetailResponse>
}