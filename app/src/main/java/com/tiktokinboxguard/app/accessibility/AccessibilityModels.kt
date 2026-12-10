package com.tiktokinboxguard.app.accessibility

enum class AccessibilityEventType {
    WINDOW_STATE_CHANGED,
    WINDOW_CONTENT_CHANGED,
    VIEW_SCROLLED,
    VIEW_CLICKED,
    OTHER
}

data class NormalizedBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
}

data class UiNodeSnapshot(
    val nodeId: Int,
    val viewIdResourceName: String = "",
    val className: String = "",
    val label: String = "",
    val contentDescription: String = "",
    val isSelected: Boolean = false,
    val isClickable: Boolean = false,
    val isScrollable: Boolean = false,
    val isEditable: Boolean = false,
    val bounds: NormalizedBounds? = null,
    val depth: Int = 0,
    val clickableAncestorId: Int? = null,
    val selectedAncestor: Boolean = false
) {
    val effectiveClickableId: Int?
        get() = if (isClickable) nodeId else clickableAncestorId

    val effectivelySelected: Boolean
        get() = isSelected || selectedAncestor

    val combinedLowerText: String
        get() = buildString {
            if (label.isNotBlank()) append(label.lowercase())
            if (contentDescription.isNotBlank()) {
                if (isNotEmpty()) append(' ')
                append(contentDescription.lowercase())
            }
        }

    val inBottomNavZone: Boolean
        get() = bounds != null && bounds.top >= 0.80f && bounds.height <= 0.22f

    val inTopHeaderZone: Boolean
        get() = bounds != null && bounds.bottom <= 0.22f
}

data class AccessibilityEventSnapshot(
    val packageName: String,
    val eventType: AccessibilityEventType,
    val windowClassName: String = "",
    val timestampMs: Long,
    val scrollX: Int = 0,
    val scrollY: Int = 0,
    val fromIndex: Int = -1,
    val toIndex: Int = -1,
    val itemCount: Int = -1,
    val scrollDeltaX: Int = 0,
    val scrollDeltaY: Int = 0,
    val nodes: List<UiNodeSnapshot> = emptyList(),
    val rootAvailable: Boolean = true,
    val contentFingerprint: String = "",
    val sourceNodeViewId: String = "",
    val sourceNodeClassName: String = ""
)

sealed class ActionCommand {
    data object None : ActionCommand()
    data class ClickNode(val nodeId: Int, val reason: String) : ActionCommand()
    data class GlobalBack(val reason: String) : ActionCommand()
    data class GlobalHome(val reason: String) : ActionCommand()
}

enum class ScrollTransitionType {
    NONE,
    COMMENT_OR_CAPTION_SCROLL,
    HORIZONTAL_SWIPE,
    VERTICAL_CONTENT_TRANSITION,
    AMBIGUOUS_SCROLL
}
