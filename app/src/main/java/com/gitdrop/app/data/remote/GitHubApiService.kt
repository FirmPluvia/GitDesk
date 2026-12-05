package com.gitdrop.app.data.remote

import com.gitdrop.app.data.remote.dto.BranchDto
import com.gitdrop.app.data.remote.dto.CreateBlobRequestDto
import com.gitdrop.app.data.remote.dto.CreateBlobResponseDto
import com.gitdrop.app.data.remote.dto.CreateCommitRequestDto
import com.gitdrop.app.data.remote.dto.CreateCommitResponseDto
import com.gitdrop.app.data.remote.dto.CreateRefRequestDto
import com.gitdrop.app.data.remote.dto.CreateRepoRequestDto
import com.gitdrop.app.data.remote.dto.CreateTreeRequestDto
import com.gitdrop.app.data.remote.dto.CreateTreeResponseDto
import com.gitdrop.app.data.remote.dto.DeleteFileRequestDto
import com.gitdrop.app.data.remote.dto.GitCommitDetailDto
import com.gitdrop.app.data.remote.dto.GitHubRepoDetailDto
import com.gitdrop.app.data.remote.dto.GitHubRepoDto
import com.gitdrop.app.data.remote.dto.GitHubUserDto
import com.gitdrop.app.data.remote.dto.GitRefDto
import com.gitdrop.app.data.remote.dto.GitTreeResponseDto
import com.gitdrop.app.data.remote.dto.PutFileContentRequestDto
import com.gitdrop.app.data.remote.dto.PutFileContentResponseDto
import com.gitdrop.app.data.remote.dto.ReplaceTopicsRequestDto
import com.gitdrop.app.data.remote.dto.ReplaceTopicsResponseDto
import com.gitdrop.app.data.remote.dto.RepoCommitListItemDto
import com.gitdrop.app.data.remote.dto.UpdateFileContentRequestDto
import com.gitdrop.app.data.remote.dto.UpdateRefRequestDto
import com.gitdrop.app.data.remote.dto.UpdateRepoRequestDto
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface GitHubApiService {
    @GET("user")
    suspend fun getAuthenticatedUser(): Response<GitHubUserDto>

    @GET("user/repos")
    suspend fun listUserRepos(
        @Query("sort") sort: String = "updated",
        @Query("direction") direction: String = "desc",
        @Query("affiliation") affiliation: String = "owner,collaborator,organization_member",
        @Query("per_page") perPage: Int = 50,
        @Query("page") page: Int = 1
    ): List<GitHubRepoDto>

    @POST("user/repos")
    suspend fun createRepository(
        @Body body: CreateRepoRequestDto
    ): Response<GitHubRepoDto>

    @GET("repos/{owner}/{repo}")
    suspend fun getRepositoryDetail(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<GitHubRepoDetailDto>

    @PATCH("repos/{owner}/{repo}")
    suspend fun updateRepository(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: UpdateRepoRequestDto
    ): Response<GitHubRepoDetailDto>

    @PUT("repos/{owner}/{repo}/topics")
    suspend fun replaceTopics(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: ReplaceTopicsRequestDto
    ): Response<ReplaceTopicsResponseDto>

    @DELETE("repos/{owner}/{repo}")
    suspend fun deleteRepository(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<Unit>

    @GET("repos/{owner}/{repo}/branches")
    suspend fun listBranches(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 100
    ): List<BranchDto>

    @GET("repos/{owner}/{repo}/commits")
    suspend fun listCommits(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("sha") branch: String,
        @Query("per_page") perPage: Int = 20
    ): List<RepoCommitListItemDto>

    // --- Contents API for Code Browser & Editor ---
    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getContents(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Query("ref") ref: String
    ): Response<JsonElement>

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun updateFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body body: UpdateFileContentRequestDto
    ): Response<PutFileContentResponseDto>

    @HTTP(method = "DELETE", path = "repos/{owner}/{repo}/contents/{path}", hasBody = true)
    suspend fun deleteFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body body: DeleteFileRequestDto
    ): Response<PutFileContentResponseDto>

    // --- Git Data API ---
    @GET("repos/{owner}/{repo}/git/ref/heads/{branch}")
    suspend fun getBranchRef(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch", encoded = true) branch: String
    ): Response<GitRefDto>

    @GET("repos/{owner}/{repo}/git/commits/{commit_sha}")
    suspend fun getGitCommit(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("commit_sha") commitSha: String
    ): Response<GitCommitDetailDto>

    @GET("repos/{owner}/{repo}/git/trees/{tree_sha}")
    suspend fun getGitTree(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("tree_sha") treeSha: String,
        @Query("recursive") recursive: Int = 1
    ): Response<GitTreeResponseDto>

    @POST("repos/{owner}/{repo}/git/blobs")
    suspend fun createBlob(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateBlobRequestDto
    ): Response<CreateBlobResponseDto>

    @POST("repos/{owner}/{repo}/git/trees")
    suspend fun createTree(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateTreeRequestDto
    ): Response<CreateTreeResponseDto>

    @POST("repos/{owner}/{repo}/git/commits")
    suspend fun createCommit(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateCommitRequestDto
    ): Response<CreateCommitResponseDto>

    @PATCH("repos/{owner}/{repo}/git/refs/heads/{branch}")
    suspend fun updateRef(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch", encoded = true) branch: String,
        @Body body: UpdateRefRequestDto
    ): Response<GitRefDto>

    @POST("repos/{owner}/{repo}/git/refs")
    suspend fun createRef(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateRefRequestDto
    ): Response<GitRefDto>

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun putFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body body: PutFileContentRequestDto
    ): Response<PutFileContentResponseDto>
}
