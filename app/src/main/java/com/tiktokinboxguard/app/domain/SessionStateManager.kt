package com.tiktokinboxguard.app.domain

import java.util.UUID

data class TikTokPostToken(
    val tokenId: String,
    val issuedAtMs: Long,
    val originStateName: String,
    val contentFingerprint: String,
    val active: Boolean = true
)

data class InstagramReelToken(
    val tokenId: String,
    val issuedAtMs: Long,
    val originStateName: String,
    val contentFingerprint: String,
    val active: Boolean = true
)

class SessionStateManager(
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private var tikTokPostToken: TikTokPostToken? = null
    private var instagramReelToken: InstagramReelToken? = null

    private var tikTokSessionId: Long = 0L
    private var instagramSessionId: Long = 0L

    fun currentTikTokToken(): TikTokPostToken? = tikTokPostToken?.takeIf { it.active }

    fun currentInstagramToken(): InstagramReelToken? = instagramReelToken?.takeIf { it.active }

    fun startNewTikTokSession(): Long {
        invalidateTikTokPostToken()
        tikTokSessionId += 1L
        return tikTokSessionId
    }

    fun startNewInstagramSession(): Long {
        invalidateInstagramReelToken()
        instagramSessionId += 1L
        return instagramSessionId
    }

    fun currentTikTokSessionId(): Long = tikTokSessionId

    fun currentInstagramSessionId(): Long = instagramSessionId

    fun issueTikTokPostToken(
        originStateName: String,
        contentFingerprint: String
    ): TikTokPostToken {
        val token = TikTokPostToken(
            tokenId = "tt_${UUID.randomUUID()}",
            issuedAtMs = clock(),
            originStateName = originStateName,
            contentFingerprint = contentFingerprint,
            active = true
        )
        tikTokPostToken = token
        return token
    }

    fun invalidateTikTokPostToken() {
        tikTokPostToken = tikTokPostToken?.copy(active = false)
        tikTokPostToken = null
    }

    fun issueInstagramReelToken(
        originStateName: String,
        contentFingerprint: String
    ): InstagramReelToken {
        val token = InstagramReelToken(
            tokenId = "ig_${UUID.randomUUID()}",
            issuedAtMs = clock(),
            originStateName = originStateName,
            contentFingerprint = contentFingerprint,
            active = true
        )
        instagramReelToken = token
        return token
    }

    fun invalidateInstagramReelToken() {
        instagramReelToken = instagramReelToken?.copy(active = false)
        instagramReelToken = null
    }

    fun onPackageFocused(packageName: String) {
        if (!PackageConstants.isTikTokPackage(packageName)) {
            invalidateTikTokPostToken()
        }
        if (!PackageConstants.isInstagramPackage(packageName)) {
            invalidateInstagramReelToken()
        }
    }

    fun invalidateAll() {
        invalidateTikTokPostToken()
        invalidateInstagramReelToken()
    }
}
