package com.example.data.remote

import com.example.data.model.AuthLoginRequest
import com.example.data.model.AuthSessionDto
import com.example.data.model.AuthUserDto
import com.example.data.model.CategoryDto
import com.example.data.model.DownloadEventDto
import com.example.data.model.FavouriteDto
import com.example.data.model.FavouriteWriteDto
import com.example.data.model.ProjectDto
import com.example.data.model.ProjectWriteDto
import com.example.data.model.RecordDownloadRequest
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SupabaseApi {
  // ---------------- Auth (GoTrue) ----------------
  @POST("auth/v1/token?grant_type=password")
  suspend fun signInWithPassword(
    @Header("apikey") apiKey: String,
    @Body request: AuthLoginRequest,
  ): Response<AuthSessionDto>

  @GET("auth/v1/user")
  suspend fun getCurrentUser(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
  ): Response<AuthUserDto>

  @POST("auth/v1/logout")
  suspend fun signOut(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
  ): Response<Unit>

  // ---------------- Categories ----------------
  @GET("rest/v1/categories")
  suspend fun getCategories(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Query("select") select: String = "*",
    @Query("order") order: String = "sort_order.asc",
  ): Response<List<CategoryDto>>

  // ---------------- Projects ----------------
  @GET("rest/v1/projects")
  suspend fun getPublishedProjects(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Query("select") select: String = "*",
    @Query("is_published") isPublished: String = "eq.true",
    @Query("order") order: String = "created_at.desc",
  ): Response<List<ProjectDto>>

  @GET("rest/v1/projects")
  suspend fun getAllProjectsAdmin(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Query("select") select: String = "*",
    @Query("order") order: String = "created_at.desc",
  ): Response<List<ProjectDto>>

  @GET("rest/v1/projects")
  suspend fun getProjectById(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Query("id") idFilter: String,
    @Query("select") select: String = "*",
    @Query("limit") limit: Int = 1,
  ): Response<List<ProjectDto>>

  @Headers("Prefer: return=representation")
  @POST("rest/v1/projects")
  suspend fun createProject(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Body project: ProjectWriteDto,
  ): Response<List<ProjectDto>>

  @Headers("Prefer: return=representation")
  @PATCH("rest/v1/projects")
  suspend fun updateProject(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Query("id") idFilter: String,
    @Body project: ProjectWriteDto,
  ): Response<List<ProjectDto>>

  @DELETE("rest/v1/projects")
  suspend fun deleteProject(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Query("id") idFilter: String,
  ): Response<Unit>

  // ---------------- Favourites ----------------
  @GET("rest/v1/favourites")
  suspend fun getFavourites(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Query("device_key") deviceKeyFilter: String,
    @Query("select") select: String = "*",
  ): Response<List<FavouriteDto>>

  @POST("rest/v1/favourites")
  @Headers("Prefer: return=minimal")
  suspend fun addFavourite(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Body payload: FavouriteWriteDto,
  ): Response<Unit>

  @DELETE("rest/v1/favourites")
  suspend fun removeFavourite(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Query("device_key") deviceKeyFilter: String,
    @Query("project_id") projectIdFilter: String,
  ): Response<Unit>

  // ---------------- Download Analytics ----------------
  @POST("rest/v1/rpc/record_download")
  suspend fun recordDownload(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Body request: RecordDownloadRequest,
  ): Response<Long>

  @GET("rest/v1/download_events")
  suspend fun getDownloadEventsAdmin(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Query("select") select: String = "*",
    @Query("order") order: String = "created_at.desc",
    @Query("limit") limit: Int = 500,
  ): Response<List<DownloadEventDto>>

  // ---------------- Storage Upload ----------------
  @POST("storage/v1/object/{bucket}/{path}")
  suspend fun uploadObject(
    @Header("apikey") apiKey: String,
    @Header("Authorization") bearerToken: String,
    @Header("x-upsert") upsert: String = "true",
    @Header("Content-Type") contentType: String,
    @Path("bucket") bucket: String,
    @Path(value = "path", encoded = true) objectPath: String,
    @Body fileBody: RequestBody,
  ): Response<Unit>
}
