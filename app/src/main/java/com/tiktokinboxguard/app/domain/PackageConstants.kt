package com.tiktokinboxguard.app.domain

object PackageConstants {
    const val TIKTOK_PACKAGE = "com.zhiliaoapp.musically"
    const val TIKTOK_ASIA_PACKAGE = "com.ss.android.ugc.trill"
    const val INSTAGRAM_PACKAGE = "com.instagram.android"

    val TIKTOK_PACKAGES: Set<String> = setOf(
        TIKTOK_PACKAGE,
        TIKTOK_ASIA_PACKAGE
    )

    val SUPPORTED_PACKAGES: Set<String> = TIKTOK_PACKAGES + INSTAGRAM_PACKAGE

    fun isTikTokPackage(packageName: String?): Boolean = packageName in TIKTOK_PACKAGES

    fun isInstagramPackage(packageName: String?): Boolean = packageName == INSTAGRAM_PACKAGE
}
