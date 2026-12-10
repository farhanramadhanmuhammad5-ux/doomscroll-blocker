package com.tiktokinboxguard.app.accessibility

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.security.MessageDigest

data class InspectionResult(
    val snapshot: AccessibilityEventSnapshot,
    val clickableNodeMap: Map<Int, AccessibilityNodeInfo>
)

class AccessibilityNodeInspector {

    fun inspect(
        event: AccessibilityEvent,
        rootNode: AccessibilityNodeInfo?,
        timestampMs: Long
    ): InspectionResult {
        val packageName = event.packageName?.toString().orEmpty()
        val eventType = mapEventType(event.eventType)
        val windowClassName = event.className?.toString().orEmpty()
        val sourceNode = event.source
        val sourceViewId = sourceNode?.viewIdResourceName?.lowercase().orEmpty()
        val sourceClassName = sourceNode?.className?.toString().orEmpty()

        val scrollDeltaX = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            event.scrollDeltaX
        } else {
            0
        }
        val scrollDeltaY = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            event.scrollDeltaY
        } else {
            0
        }

        if (rootNode == null) {
            return InspectionResult(
                snapshot = AccessibilityEventSnapshot(
                    packageName = packageName,
                    eventType = eventType,
                    windowClassName = windowClassName,
                    timestampMs = timestampMs,
                    scrollX = event.scrollX,
                    scrollY = event.scrollY,
                    fromIndex = event.fromIndex,
                    toIndex = event.toIndex,
                    itemCount = event.itemCount,
                    scrollDeltaX = scrollDeltaX,
                    scrollDeltaY = scrollDeltaY,
                    nodes = emptyList(),
                    rootAvailable = false,
                    contentFingerprint = "",
                    sourceNodeViewId = sourceViewId,
                    sourceNodeClassName = sourceClassName
                ),
                clickableNodeMap = emptyMap()
            )
        }

        val rootBounds = Rect().also { rootNode.getBoundsInScreen(it) }
        val rootWidth = rootBounds.width().coerceAtLeast(1).toFloat()
        val rootHeight = rootBounds.height().coerceAtLeast(1).toFloat()

        val collectedNodes = mutableListOf<UiNodeSnapshot>()
        val nodeMap = mutableMapOf<Int, AccessibilityNodeInfo>()
        val fingerprintBuilder = StringBuilder()

        data class QueueEntry(
            val node: AccessibilityNodeInfo,
            val depth: Int,
            val clickableAncestorId: Int?,
            val selectedAncestor: Boolean
        )

        val queue = ArrayDeque<QueueEntry>()
        queue.add(QueueEntry(rootNode, 0, null, false))

        var nextId = 0
        while (queue.isNotEmpty() && collectedNodes.size < MAX_INSPECTED_NODES) {
            val (node, depth, clickableAncestorId, selectedAncestor) = queue.removeFirst()
            if (depth > MAX_TREE_DEPTH) continue

            val rect = Rect().also { node.getBoundsInScreen(it) }
            val normBounds = NormalizedBounds(
                left = ((rect.left - rootBounds.left) / rootWidth).coerceIn(0f, 1f),
                top = ((rect.top - rootBounds.top) / rootHeight).coerceIn(0f, 1f),
                right = ((rect.right - rootBounds.left) / rootWidth).coerceIn(0f, 1f),
                bottom = ((rect.bottom - rootBounds.top) / rootHeight).coerceIn(0f, 1f)
            )

            val viewId = node.viewIdResourceName?.lowercase().orEmpty()
            val className = node.className?.toString().orEmpty()
            val isPassword = node.isPassword

            // Privacy rule: Never read password fields, never read long message text, only short UI chrome labels.
            val safeLabel = if (isPassword) {
                ""
            } else {
                sanitizeUiChromeText(node.text?.toString(), node.isEditable)
            }
            val safeDesc = if (isPassword) {
                ""
            } else {
                sanitizeUiChromeText(node.contentDescription?.toString(), node.isEditable)
            }

            val currentId = nextId++
            val uiSnapshot = UiNodeSnapshot(
                nodeId = currentId,
                viewIdResourceName = viewId,
                className = className,
                label = safeLabel,
                contentDescription = safeDesc,
                isSelected = node.isSelected,
                isClickable = node.isClickable,
                isScrollable = node.isScrollable,
                isEditable = node.isEditable,
                bounds = normBounds,
                depth = depth,
                clickableAncestorId = clickableAncestorId,
                selectedAncestor = selectedAncestor
            )
            collectedNodes.add(uiSnapshot)

            if (node.isClickable) {
                nodeMap[currentId] = node
            }

            // Build non-PII structural fingerprint for detecting single-post/reel replacement
            if (viewId.isNotEmpty() || node.isSelected || node.isScrollable) {
                fingerprintBuilder
                    .append(viewId).append('|')
                    .append(className.substringAfterLast('.')).append('|')
                    .append(if (node.isSelected) '1' else '0').append('|')
                    .append((normBounds.top * 10).toInt()).append(';')
            }

            val nextClickableAncestor = if (node.isClickable) currentId else clickableAncestorId
            val nextSelectedAncestor = selectedAncestor || node.isSelected
            val childCount = node.childCount.coerceAtMost(MAX_CHILDREN_PER_NODE)
            for (i in 0 until childCount) {
                val child = node.getChild(i) ?: continue
                queue.add(
                    QueueEntry(
                        node = child,
                        depth = depth + 1,
                        clickableAncestorId = nextClickableAncestor,
                        selectedAncestor = nextSelectedAncestor
                    )
                )
            }
        }

        val snapshot = AccessibilityEventSnapshot(
            packageName = packageName,
            eventType = eventType,
            windowClassName = windowClassName,
            timestampMs = timestampMs,
            scrollX = event.scrollX,
            scrollY = event.scrollY,
            fromIndex = event.fromIndex,
            toIndex = event.toIndex,
            itemCount = event.itemCount,
            scrollDeltaX = scrollDeltaX,
            scrollDeltaY = scrollDeltaY,
            nodes = collectedNodes,
            rootAvailable = true,
            contentFingerprint = hashFingerprint(fingerprintBuilder.toString()),
            sourceNodeViewId = sourceViewId,
            sourceNodeClassName = sourceClassName
        )

        return InspectionResult(
            snapshot = snapshot,
            clickableNodeMap = nodeMap
        )
    }

    private fun sanitizeUiChromeText(raw: String?, isEditable: Boolean): String {
        if (raw.isNullOrBlank()) return ""
        val trimmed = raw.trim()
        // Never copy long message paragraphs or chat text; only short UI labels/hints.
        if (trimmed.length > MAX_CHROME_LABEL_LENGTH) return ""
        if (isEditable && trimmed.contains('\n')) return ""
        return trimmed
    }

    private fun hashFingerprint(raw: String): String {
        if (raw.isEmpty()) return ""
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    private fun mapEventType(type: Int): AccessibilityEventType {
        return when (type) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> AccessibilityEventType.WINDOW_STATE_CHANGED
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> AccessibilityEventType.WINDOW_CONTENT_CHANGED
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> AccessibilityEventType.VIEW_SCROLLED
            AccessibilityEvent.TYPE_VIEW_CLICKED -> AccessibilityEventType.VIEW_CLICKED
            else -> AccessibilityEventType.OTHER
        }
    }

    companion object {
        private const val MAX_INSPECTED_NODES = 300
        private const val MAX_TREE_DEPTH = 22
        private const val MAX_CHILDREN_PER_NODE = 32
        private const val MAX_CHROME_LABEL_LENGTH = 42
    }
}
