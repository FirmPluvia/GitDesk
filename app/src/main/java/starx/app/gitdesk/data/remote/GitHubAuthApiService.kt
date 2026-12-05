package starx.app.gitdesk.data.remote

import starx.app.gitdesk.data.remote.dto.DeviceCodeResponseDto
import starx.app.gitdesk.data.remote.dto.OAuthTokenResponseDto
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Url

interface GitHubAuthApiService {
    @FormUrlEncoded
    @Headers("Accept: application/json")
    @POST
    suspend fun requestDeviceCode(
        @Url url: String,
        @Field("client_id") clientId: String,
        @Field("scope") scope: String = "repo delete_repo read:user"
    ): DeviceCodeResponseDto

    @FormUrlEncoded
    @Headers("Accept: application/json")
    @POST
    suspend fun pollAccessToken(
        @Url url: String,
        @Field("client_id") clientId: String,
        @Field("device_code") deviceCode: String,
        @Field("grant_type") grantType: String = "urn:ietf:params:oauth:grant-type:device_code"
    ): OAuthTokenResponseDto
}
