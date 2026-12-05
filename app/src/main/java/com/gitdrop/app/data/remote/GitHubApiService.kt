package com.gitdrop.app.data.remote

import com.gitdrop.app.data.remote.dto.BranchDto
import com.gitdrop.app.data.remote.dto.CreateBlobRequestDto
import com.gitdrop.app.data.remote.dto.CreateBlobResponseDto
import com.gitdrop.app.data.remote.dto.CreateCommitRequestDto
import com.gitdrop.app.data.remote.dto.CreateCommitResponseDto
import com.gitdrop.app.data.remote.dto.CreateRefRequestDto
import com.gitdrop.app.data.remote.dto.CreateTreeRequestDto
import com.gitdrop.app.data.remote.dto.CreateTreeResponseDto
import com.gitdrop.app.data.remote.dto.GitCommitDetailDto
import com.gitdrop.app.data.remote.dto.GitRefDto
import com.gitdrop.app.data.remote.dto.GitTreeResponseDto
import com.gitdrop.app.data.remote.dto.GitHubRepoDto
import com.gitdrop.app.data.remote.dto.GitHubUserDto
import com.gitdrop.app.data.remote.dto.PutFileContentRequestDto
import com.gitdrop.app.data.remote.dto.PutFileContentResponseDto
import com.gitdrop.app.data.remote.dto.UpdateRefRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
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

    @GET("repos/{owner}/{repo}/branches")
    suspend fun listBranches(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 100
    ): List<BranchDto>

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

    // Fallback to initialize a completely empty repository
    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun putFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Body body: PutFileContentRequestDto
    ): Response<PutFileContentResponseDto>
}
