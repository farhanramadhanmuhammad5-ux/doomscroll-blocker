package com.tiktokinboxguard.app.domain

import com.tiktokinboxguard.app.accessibility.ActionCommand

class NavigationController(
    private val redirectCooldownMs: Long = 550L,
    private val backCooldownMs: Long = 500L,
    private val exitCooldownMs: Long = 800L
) {
    private var lastRedirectActionAtMs: Long = 0L
    private var lastBackActionAtMs: Long = 0L
    private var lastExitActionAtMs: Long = 0L

    fun canExecute(command: ActionCommand, nowMs: Long): Boolean {
        return when (command) {
            ActionCommand.None -> true
            is ActionCommand.ClickNode -> {
                if (nowMs - lastRedirectActionAtMs >= redirectCooldownMs) {
                    lastRedirectActionAtMs = nowMs
                    true
                } else {
                    false
                }
            }
            is ActionCommand.GlobalBack -> {
                if (nowMs - lastBackActionAtMs >= backCooldownMs) {
                    lastBackActionAtMs = nowMs
                    true
                } else {
                    false
                }
            }
            is ActionCommand.GlobalHome -> {
                if (nowMs - lastExitActionAtMs >= exitCooldownMs) {
                    lastExitActionAtMs = nowMs
                    true
                } else {
                    false
                }
            }
        }
    }

    fun reset() {
        lastRedirectActionAtMs = 0L
        lastBackActionAtMs = 0L
        lastExitActionAtMs = 0L
    }
}
