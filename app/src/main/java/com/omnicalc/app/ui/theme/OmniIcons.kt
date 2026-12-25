package com.omnicalc.app.ui.theme

import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Subset of Apache-2.0 Material Rounded icons extracted from material-icons-extended 1.7.5
 * so the app does not bundle the full ~35 MB extended icon artifact.
 */
object OmniIcons {
    private var _backspace: ImageVector? = null
    val Backspace: ImageVector
        get() {
            _backspace?.let { return it }
            val icon = materialIcon(name = "AutoMirrored.Rounded.Backspace", autoMirror = true) {
                materialPath {
                    moveTo(22.0f, 3.0f)
                    lineTo(7.0f, 3.0f)
                    curveToRelative(-0.69f, 0.0f, -1.23f, 0.35f, -1.59f, 0.88f)
                    lineTo(0.37f, 11.45f)
                    curveToRelative(-0.22f, 0.34f, -0.22f, 0.77f, 0.0f, 1.11f)
                    lineToRelative(5.04f, 7.56f)
                    curveToRelative(0.36f, 0.52f, 0.9f, 0.88f, 1.59f, 0.88f)
                    horizontalLineToRelative(15.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    lineTo(24.0f, 5.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(18.3f, 16.3f)
                    curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0.0f)
                    lineTo(14.0f, 13.41f)
                    lineToRelative(-2.89f, 2.89f)
                    curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0.0f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0.0f, -1.41f)
                    lineTo(12.59f, 12.0f)
                    lineTo(9.7f, 9.11f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0.0f, -1.41f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
                    lineTo(14.0f, 10.59f)
                    lineToRelative(2.89f, -2.89f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
                    curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0.0f, 1.41f)
                    lineTo(15.41f, 12.0f)
                    lineToRelative(2.89f, 2.89f)
                    curveToRelative(0.38f, 0.38f, 0.38f, 1.02f, 0.0f, 1.41f)
                    close()
                }
            }
            _backspace = icon
            return icon
        }

    private var _menuBook: ImageVector? = null
    val MenuBook: ImageVector
        get() {
            _menuBook?.let { return it }
            val icon = materialIcon(name = "AutoMirrored.Rounded.MenuBook", autoMirror = true) {
                materialPath {
                    moveTo(17.5f, 4.5f)
                    curveToRelative(-1.95f, 0.0f, -4.05f, 0.4f, -5.5f, 1.5f)
                    curveToRelative(-1.45f, -1.1f, -3.55f, -1.5f, -5.5f, -1.5f)
                    curveToRelative(-1.45f, 0.0f, -2.99f, 0.22f, -4.28f, 0.79f)
                    curveTo(1.49f, 5.62f, 1.0f, 6.33f, 1.0f, 7.14f)
                    lineToRelative(0.0f, 11.28f)
                    curveToRelative(0.0f, 1.3f, 1.22f, 2.26f, 2.48f, 1.94f)
                    curveTo(4.46f, 20.11f, 5.5f, 20.0f, 6.5f, 20.0f)
                    curveToRelative(1.56f, 0.0f, 3.22f, 0.26f, 4.56f, 0.92f)
                    curveToRelative(0.6f, 0.3f, 1.28f, 0.3f, 1.87f, 0.0f)
                    curveToRelative(1.34f, -0.67f, 3.0f, -0.92f, 4.56f, -0.92f)
                    curveToRelative(1.0f, 0.0f, 2.04f, 0.11f, 3.02f, 0.36f)
                    curveToRelative(1.26f, 0.33f, 2.48f, -0.63f, 2.48f, -1.94f)
                    lineToRelative(0.0f, -11.28f)
                    curveToRelative(0.0f, -0.81f, -0.49f, -1.52f, -1.22f, -1.85f)
                    curveTo(20.49f, 4.72f, 18.95f, 4.5f, 17.5f, 4.5f)
                    close()
                    moveTo(21.0f, 17.23f)
                    curveToRelative(0.0f, 0.63f, -0.58f, 1.09f, -1.2f, 0.98f)
                    curveToRelative(-0.75f, -0.14f, -1.53f, -0.2f, -2.3f, -0.2f)
                    curveToRelative(-1.7f, 0.0f, -4.15f, 0.65f, -5.5f, 1.5f)
                    verticalLineTo(8.0f)
                    curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                    curveToRelative(0.92f, 0.0f, 1.83f, 0.09f, 2.7f, 0.28f)
                    curveToRelative(0.46f, 0.1f, 0.8f, 0.51f, 0.8f, 0.98f)
                    verticalLineTo(17.23f)
                    close()
                }
                materialPath {
                    moveTo(13.98f, 11.01f)
                    curveToRelative(-0.32f, 0.0f, -0.61f, -0.2f, -0.71f, -0.52f)
                    curveToRelative(-0.13f, -0.39f, 0.09f, -0.82f, 0.48f, -0.94f)
                    curveToRelative(1.54f, -0.5f, 3.53f, -0.66f, 5.36f, -0.45f)
                    curveToRelative(0.41f, 0.05f, 0.71f, 0.42f, 0.66f, 0.83f)
                    curveToRelative(-0.05f, 0.41f, -0.42f, 0.71f, -0.83f, 0.66f)
                    curveToRelative(-1.62f, -0.19f, -3.39f, -0.04f, -4.73f, 0.39f)
                    curveTo(14.13f, 10.99f, 14.05f, 11.01f, 13.98f, 11.01f)
                    close()
                }
                materialPath {
                    moveTo(13.98f, 13.67f)
                    curveToRelative(-0.32f, 0.0f, -0.61f, -0.2f, -0.71f, -0.52f)
                    curveToRelative(-0.13f, -0.39f, 0.09f, -0.82f, 0.48f, -0.94f)
                    curveToRelative(1.53f, -0.5f, 3.53f, -0.66f, 5.36f, -0.45f)
                    curveToRelative(0.41f, 0.05f, 0.71f, 0.42f, 0.66f, 0.83f)
                    curveToRelative(-0.05f, 0.41f, -0.42f, 0.71f, -0.83f, 0.66f)
                    curveToRelative(-1.62f, -0.19f, -3.39f, -0.04f, -4.73f, 0.39f)
                    curveTo(14.13f, 13.66f, 14.05f, 13.67f, 13.98f, 13.67f)
                    close()
                }
                materialPath {
                    moveTo(13.98f, 16.33f)
                    curveToRelative(-0.32f, 0.0f, -0.61f, -0.2f, -0.71f, -0.52f)
                    curveToRelative(-0.13f, -0.39f, 0.09f, -0.82f, 0.48f, -0.94f)
                    curveToRelative(1.53f, -0.5f, 3.53f, -0.66f, 5.36f, -0.45f)
                    curveToRelative(0.41f, 0.05f, 0.71f, 0.42f, 0.66f, 0.83f)
                    curveToRelative(-0.05f, 0.41f, -0.42f, 0.7f, -0.83f, 0.66f)
                    curveToRelative(-1.62f, -0.19f, -3.39f, -0.04f, -4.73f, 0.39f)
                    curveTo(14.13f, 16.32f, 14.05f, 16.33f, 13.98f, 16.33f)
                    close()
                }
            }
            _menuBook = icon
            return icon
        }

    private var _openInNew: ImageVector? = null
    val OpenInNew: ImageVector
        get() {
            _openInNew?.let { return it }
            val icon = materialIcon(name = "AutoMirrored.Rounded.OpenInNew", autoMirror = true) {
                materialPath {
                    moveTo(18.0f, 19.0f)
                    horizontalLineTo(6.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineTo(6.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(5.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineTo(5.0f)
                    curveToRelative(-1.11f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(14.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(14.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineToRelative(-6.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(5.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    close()
                    moveTo(14.0f, 4.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(2.59f)
                    lineToRelative(-9.13f, 9.13f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
                    lineTo(19.0f, 6.41f)
                    verticalLineTo(9.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineTo(4.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-5.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    close()
                }
            }
            _openInNew = icon
            return icon
        }

    private var _redo: ImageVector? = null
    val Redo: ImageVector
        get() {
            _redo?.let { return it }
            val icon = materialIcon(name = "AutoMirrored.Rounded.Redo", autoMirror = true) {
                materialPath {
                    moveTo(18.4f, 10.6f)
                    curveTo(16.55f, 8.99f, 14.15f, 8.0f, 11.5f, 8.0f)
                    curveToRelative(-4.16f, 0.0f, -7.74f, 2.42f, -9.44f, 5.93f)
                    curveToRelative(-0.32f, 0.67f, 0.04f, 1.47f, 0.75f, 1.71f)
                    curveToRelative(0.59f, 0.2f, 1.23f, -0.08f, 1.5f, -0.64f)
                    curveToRelative(1.3f, -2.66f, 4.03f, -4.5f, 7.19f, -4.5f)
                    curveToRelative(1.95f, 0.0f, 3.73f, 0.72f, 5.12f, 1.88f)
                    lineToRelative(-1.91f, 1.91f)
                    curveToRelative(-0.63f, 0.63f, -0.19f, 1.71f, 0.7f, 1.71f)
                    horizontalLineTo(21.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineTo(9.41f)
                    curveToRelative(0.0f, -0.89f, -1.08f, -1.34f, -1.71f, -0.71f)
                    lineToRelative(-1.89f, 1.9f)
                    close()
                }
            }
            _redo = icon
            return icon
        }

    private var _showChart: ImageVector? = null
    val ShowChart: ImageVector
        get() {
            _showChart?.let { return it }
            val icon = materialIcon(name = "AutoMirrored.Rounded.ShowChart", autoMirror = true) {
                materialPath {
                    moveTo(4.2f, 17.78f)
                    lineToRelative(5.3f, -5.3f)
                    lineToRelative(3.25f, 3.25f)
                    curveToRelative(0.41f, 0.41f, 1.07f, 0.39f, 1.45f, -0.04f)
                    lineToRelative(7.17f, -8.07f)
                    curveToRelative(0.35f, -0.39f, 0.33f, -0.99f, -0.04f, -1.37f)
                    curveToRelative(-0.4f, -0.4f, -1.07f, -0.39f, -1.45f, 0.04f)
                    lineToRelative(-6.39f, 7.18f)
                    lineToRelative(-3.29f, -3.29f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
                    lineToRelative(-6.09f, 6.1f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
                    lineToRelative(0.09f, 0.09f)
                    curveToRelative(0.39f, 0.39f, 1.03f, 0.39f, 1.41f, 0.0f)
                    close()
                }
            }
            _showChart = icon
            return icon
        }

    private var _undo: ImageVector? = null
    val Undo: ImageVector
        get() {
            _undo?.let { return it }
            val icon = materialIcon(name = "AutoMirrored.Rounded.Undo", autoMirror = true) {
                materialPath {
                    moveTo(12.5f, 8.0f)
                    curveToRelative(-2.65f, 0.0f, -5.05f, 0.99f, -6.9f, 2.6f)
                    lineTo(3.71f, 8.71f)
                    curveTo(3.08f, 8.08f, 2.0f, 8.52f, 2.0f, 9.41f)
                    verticalLineTo(15.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(5.59f)
                    curveToRelative(0.89f, 0.0f, 1.34f, -1.08f, 0.71f, -1.71f)
                    lineToRelative(-1.91f, -1.91f)
                    curveToRelative(1.39f, -1.16f, 3.16f, -1.88f, 5.12f, -1.88f)
                    curveToRelative(3.16f, 0.0f, 5.89f, 1.84f, 7.19f, 4.5f)
                    curveToRelative(0.27f, 0.56f, 0.91f, 0.84f, 1.5f, 0.64f)
                    curveToRelative(0.71f, -0.23f, 1.07f, -1.04f, 0.75f, -1.72f)
                    curveTo(20.23f, 10.42f, 16.65f, 8.0f, 12.5f, 8.0f)
                    close()
                }
            }
            _undo = icon
            return icon
        }

    private var _accountBalance: ImageVector? = null
    val AccountBalance: ImageVector
        get() {
            _accountBalance?.let { return it }
            val icon = materialIcon(name = "Rounded.AccountBalance") {
                materialPath {
                    moveTo(4.0f, 11.5f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 0.83f, 0.67f, 1.5f, 1.5f, 1.5f)
                    reflectiveCurveTo(7.0f, 16.33f, 7.0f, 15.5f)
                    verticalLineToRelative(-4.0f)
                    curveToRelative(0.0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                    reflectiveCurveTo(4.0f, 10.67f, 4.0f, 11.5f)
                    close()
                    moveTo(10.0f, 11.5f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 0.83f, 0.67f, 1.5f, 1.5f, 1.5f)
                    reflectiveCurveToRelative(1.5f, -0.67f, 1.5f, -1.5f)
                    verticalLineToRelative(-4.0f)
                    curveToRelative(0.0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                    reflectiveCurveToRelative(-1.5f, 0.67f, -1.5f, 1.5f)
                    close()
                    moveTo(3.5f, 22.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(0.83f, 0.0f, 1.5f, -0.67f, 1.5f, -1.5f)
                    reflectiveCurveToRelative(-0.67f, -1.5f, -1.5f, -1.5f)
                    horizontalLineToRelative(-16.0f)
                    curveToRelative(-0.83f, 0.0f, -1.5f, 0.67f, -1.5f, 1.5f)
                    reflectiveCurveTo(2.67f, 22.0f, 3.5f, 22.0f)
                    close()
                    moveTo(16.0f, 11.5f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 0.83f, 0.67f, 1.5f, 1.5f, 1.5f)
                    reflectiveCurveToRelative(1.5f, -0.67f, 1.5f, -1.5f)
                    verticalLineToRelative(-4.0f)
                    curveToRelative(0.0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                    reflectiveCurveToRelative(-1.5f, 0.67f, -1.5f, 1.5f)
                    close()
                    moveTo(10.57f, 1.49f)
                    lineToRelative(-7.9f, 4.16f)
                    curveToRelative(-0.41f, 0.21f, -0.67f, 0.64f, -0.67f, 1.1f)
                    curveTo(2.0f, 7.44f, 2.56f, 8.0f, 3.25f, 8.0f)
                    horizontalLineToRelative(16.51f)
                    curveTo(20.44f, 8.0f, 21.0f, 7.44f, 21.0f, 6.75f)
                    curveToRelative(0.0f, -0.46f, -0.26f, -0.89f, -0.67f, -1.1f)
                    lineToRelative(-7.9f, -4.16f)
                    curveToRelative(-0.58f, -0.31f, -1.28f, -0.31f, -1.86f, 0.0f)
                    close()
                }
            }
            _accountBalance = icon
            return icon
        }

    private var _barChart: ImageVector? = null
    val BarChart: ImageVector
        get() {
            _barChart?.let { return it }
            val icon = materialIcon(name = "Rounded.BarChart") {
                materialPath {
                    moveTo(6.0f, 20.0f)
                    lineTo(6.0f, 20.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineToRelative(-7.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineToRelative(0.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(7.0f)
                    curveTo(4.0f, 19.1f, 4.9f, 20.0f, 6.0f, 20.0f)
                    close()
                }
                materialPath {
                    moveTo(16.0f, 15.0f)
                    verticalLineToRelative(3.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(0.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineToRelative(-3.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineToRelative(0.0f)
                    curveTo(16.9f, 13.0f, 16.0f, 13.9f, 16.0f, 15.0f)
                    close()
                }
                materialPath {
                    moveTo(12.0f, 20.0f)
                    lineTo(12.0f, 20.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(6.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineToRelative(0.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(12.0f)
                    curveTo(10.0f, 19.1f, 10.9f, 20.0f, 12.0f, 20.0f)
                    close()
                }
            }
            _barChart = icon
            return icon
        }

    private var _bookmarks: ImageVector? = null
    val Bookmarks: ImageVector
        get() {
            _bookmarks?.let { return it }
            val icon = materialIcon(name = "Rounded.Bookmarks") {
                materialPath {
                    moveTo(19.0f, 18.0f)
                    lineToRelative(2.0f, 1.0f)
                    verticalLineTo(3.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineTo(8.99f)
                    curveTo(7.89f, 1.0f, 7.0f, 1.9f, 7.0f, 3.0f)
                    horizontalLineToRelative(10.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, 0.9f, 2.0f, 2.0f)
                    verticalLineToRelative(13.0f)
                    close()
                    moveTo(15.0f, 5.0f)
                    horizontalLineTo(5.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(16.0f)
                    lineToRelative(7.0f, -3.0f)
                    lineToRelative(7.0f, 3.0f)
                    verticalLineTo(7.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                }
            }
            _bookmarks = icon
            return icon
        }

    private var _calculate: ImageVector? = null
    val Calculate: ImageVector
        get() {
            _calculate?.let { return it }
            val icon = materialIcon(name = "Rounded.Calculate") {
                materialPath {
                    moveTo(19.0f, 3.0f)
                    horizontalLineTo(5.0f)
                    curveTo(3.9f, 3.0f, 3.0f, 3.9f, 3.0f, 5.0f)
                    verticalLineToRelative(14.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(14.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(5.0f)
                    curveTo(21.0f, 3.9f, 20.1f, 3.0f, 19.0f, 3.0f)
                    close()
                    moveTo(13.56f, 6.53f)
                    lineTo(13.56f, 6.53f)
                    curveToRelative(0.29f, -0.29f, 0.77f, -0.29f, 1.06f, 0.0f)
                    lineToRelative(0.88f, 0.88f)
                    lineToRelative(0.88f, -0.88f)
                    curveToRelative(0.29f, -0.29f, 0.77f, -0.29f, 1.06f, 0.0f)
                    lineToRelative(0.0f, 0.0f)
                    curveToRelative(0.29f, 0.29f, 0.29f, 0.77f, 0.0f, 1.06f)
                    lineToRelative(-0.88f, 0.88f)
                    lineToRelative(0.88f, 0.88f)
                    curveToRelative(0.29f, 0.29f, 0.29f, 0.77f, 0.0f, 1.06f)
                    verticalLineToRelative(0.0f)
                    curveToRelative(-0.29f, 0.29f, -0.77f, 0.29f, -1.06f, 0.0f)
                    lineTo(15.5f, 9.54f)
                    lineToRelative(-0.88f, 0.88f)
                    curveToRelative(-0.29f, 0.29f, -0.77f, 0.29f, -1.06f, 0.0f)
                    lineToRelative(0.0f, 0.0f)
                    curveToRelative(-0.29f, -0.29f, -0.29f, -0.77f, 0.0f, -1.06f)
                    lineToRelative(0.88f, -0.88f)
                    lineToRelative(-0.88f, -0.88f)
                    curveTo(13.26f, 7.3f, 13.26f, 6.82f, 13.56f, 6.53f)
                    close()
                    moveTo(7.0f, 7.72f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.41f, 0.0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(0.0f)
                    curveToRelative(0.0f, 0.41f, -0.34f, 0.75f, -0.75f, 0.75f)
                    horizontalLineTo(7.0f)
                    curveToRelative(-0.41f, 0.0f, -0.75f, -0.34f, -0.75f, -0.75f)
                    verticalLineToRelative(0.0f)
                    curveTo(6.25f, 8.06f, 6.59f, 7.72f, 7.0f, 7.72f)
                    close()
                    moveTo(10.75f, 16.0f)
                    horizontalLineTo(9.5f)
                    verticalLineToRelative(1.25f)
                    curveTo(9.5f, 17.66f, 9.16f, 18.0f, 8.75f, 18.0f)
                    horizontalLineToRelative(0.0f)
                    curveTo(8.34f, 18.0f, 8.0f, 17.66f, 8.0f, 17.25f)
                    verticalLineTo(16.0f)
                    horizontalLineTo(6.75f)
                    curveTo(6.34f, 16.0f, 6.0f, 15.66f, 6.0f, 15.25f)
                    verticalLineToRelative(0.0f)
                    curveToRelative(0.0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineTo(8.0f)
                    verticalLineToRelative(-1.25f)
                    curveToRelative(0.0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineToRelative(0.0f)
                    curveToRelative(0.41f, 0.0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(1.25f)
                    horizontalLineToRelative(1.25f)
                    curveToRelative(0.41f, 0.0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(0.0f)
                    curveTo(11.5f, 15.66f, 11.16f, 16.0f, 10.75f, 16.0f)
                    close()
                    moveTo(17.25f, 17.25f)
                    horizontalLineToRelative(-3.5f)
                    curveToRelative(-0.41f, 0.0f, -0.75f, -0.34f, -0.75f, -0.75f)
                    lineToRelative(0.0f, 0.0f)
                    curveToRelative(0.0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.41f, 0.0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    lineToRelative(0.0f, 0.0f)
                    curveTo(18.0f, 16.91f, 17.66f, 17.25f, 17.25f, 17.25f)
                    close()
                    moveTo(17.25f, 14.75f)
                    horizontalLineToRelative(-3.5f)
                    curveTo(13.34f, 14.75f, 13.0f, 14.41f, 13.0f, 14.0f)
                    verticalLineToRelative(0.0f)
                    curveToRelative(0.0f, -0.41f, 0.34f, -0.75f, 0.75f, -0.75f)
                    horizontalLineToRelative(3.5f)
                    curveToRelative(0.41f, 0.0f, 0.75f, 0.34f, 0.75f, 0.75f)
                    verticalLineToRelative(0.0f)
                    curveTo(18.0f, 14.41f, 17.66f, 14.75f, 17.25f, 14.75f)
                    close()
                }
            }
            _calculate = icon
            return icon
        }

    private var _cloudDone: ImageVector? = null
    val CloudDone: ImageVector
        get() {
            _cloudDone?.let { return it }
            val icon = materialIcon(name = "Rounded.CloudDone") {
                materialPath {
                    moveTo(19.35f, 10.04f)
                    curveTo(18.67f, 6.59f, 15.64f, 4.0f, 12.0f, 4.0f)
                    curveTo(9.11f, 4.0f, 6.6f, 5.64f, 5.35f, 8.04f)
                    curveTo(2.34f, 8.36f, 0.0f, 10.91f, 0.0f, 14.0f)
                    curveToRelative(0.0f, 3.31f, 2.69f, 6.0f, 6.0f, 6.0f)
                    horizontalLineToRelative(13.0f)
                    curveToRelative(2.76f, 0.0f, 5.0f, -2.24f, 5.0f, -5.0f)
                    curveToRelative(0.0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f)
                    close()
                    moveTo(10.71f, 16.29f)
                    curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0.0f)
                    lineTo(7.2f, 14.2f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0.0f, -1.41f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
                    lineTo(10.0f, 14.18f)
                    lineToRelative(4.48f, -4.48f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
                    curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0.0f, 1.41f)
                    lineToRelative(-5.18f, 5.18f)
                    close()
                }
            }
            _cloudDone = icon
            return icon
        }

    private var _cloudOff: ImageVector? = null
    val CloudOff: ImageVector
        get() {
            _cloudOff?.let { return it }
            val icon = materialIcon(name = "Rounded.CloudOff") {
                materialPath {
                    moveTo(24.0f, 15.0f)
                    curveToRelative(0.0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f)
                    curveTo(18.67f, 6.59f, 15.64f, 4.0f, 12.0f, 4.0f)
                    curveToRelative(-1.33f, 0.0f, -2.57f, 0.36f, -3.65f, 0.97f)
                    lineToRelative(1.49f, 1.49f)
                    curveTo(10.51f, 6.17f, 11.23f, 6.0f, 12.0f, 6.0f)
                    curveToRelative(3.04f, 0.0f, 5.5f, 2.46f, 5.5f, 5.5f)
                    verticalLineToRelative(0.5f)
                    horizontalLineTo(19.0f)
                    curveToRelative(1.66f, 0.0f, 3.0f, 1.34f, 3.0f, 3.0f)
                    curveToRelative(0.0f, 0.99f, -0.48f, 1.85f, -1.21f, 2.4f)
                    lineToRelative(1.41f, 1.41f)
                    curveToRelative(1.09f, -0.92f, 1.8f, -2.27f, 1.8f, -3.81f)
                    close()
                    moveTo(3.71f, 4.56f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
                    lineToRelative(2.06f, 2.06f)
                    horizontalLineToRelative(-0.42f)
                    curveToRelative(-3.28f, 0.35f, -5.76f, 3.34f, -5.29f, 6.79f)
                    curveTo(0.46f, 17.84f, 3.19f, 20.0f, 6.22f, 20.0f)
                    horizontalLineToRelative(11.51f)
                    lineToRelative(1.29f, 1.29f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
                    lineTo(5.12f, 4.56f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
                    close()
                    moveTo(6.0f, 18.0f)
                    curveToRelative(-2.21f, 0.0f, -4.0f, -1.79f, -4.0f, -4.0f)
                    reflectiveCurveToRelative(1.79f, -4.0f, 4.0f, -4.0f)
                    horizontalLineToRelative(1.73f)
                    lineToRelative(8.0f, 8.0f)
                    horizontalLineTo(6.0f)
                    close()
                }
            }
            _cloudOff = icon
            return icon
        }

    private var _cloudQueue: ImageVector? = null
    val CloudQueue: ImageVector
        get() {
            _cloudQueue?.let { return it }
            val icon = materialIcon(name = "Rounded.CloudQueue") {
                materialPath {
                    moveTo(19.35f, 10.04f)
                    curveTo(18.67f, 6.59f, 15.64f, 4.0f, 12.0f, 4.0f)
                    curveTo(9.11f, 4.0f, 6.6f, 5.64f, 5.35f, 8.04f)
                    curveTo(2.34f, 8.36f, 0.0f, 10.91f, 0.0f, 14.0f)
                    curveToRelative(0.0f, 3.31f, 2.69f, 6.0f, 6.0f, 6.0f)
                    horizontalLineToRelative(13.0f)
                    curveToRelative(2.76f, 0.0f, 5.0f, -2.24f, 5.0f, -5.0f)
                    curveToRelative(0.0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f)
                    close()
                    moveTo(19.0f, 18.0f)
                    horizontalLineTo(6.0f)
                    curveToRelative(-2.21f, 0.0f, -4.0f, -1.79f, -4.0f, -4.0f)
                    reflectiveCurveToRelative(1.79f, -4.0f, 4.0f, -4.0f)
                    horizontalLineToRelative(0.71f)
                    curveTo(7.37f, 7.69f, 9.48f, 6.0f, 12.0f, 6.0f)
                    curveToRelative(3.04f, 0.0f, 5.5f, 2.46f, 5.5f, 5.5f)
                    verticalLineToRelative(0.5f)
                    horizontalLineTo(19.0f)
                    curveToRelative(1.66f, 0.0f, 3.0f, 1.34f, 3.0f, 3.0f)
                    reflectiveCurveToRelative(-1.34f, 3.0f, -3.0f, 3.0f)
                    close()
                }
            }
            _cloudQueue = icon
            return icon
        }

    private var _contentCopy: ImageVector? = null
    val ContentCopy: ImageVector
        get() {
            _contentCopy?.let { return it }
            val icon = materialIcon(name = "Rounded.ContentCopy") {
                materialPath {
                    moveTo(15.0f, 20.0f)
                    horizontalLineTo(5.0f)
                    verticalLineTo(7.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(0.0f)
                    curveTo(3.45f, 6.0f, 3.0f, 6.45f, 3.0f, 7.0f)
                    verticalLineToRelative(13.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(10.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineToRelative(0.0f)
                    curveTo(16.0f, 20.45f, 15.55f, 20.0f, 15.0f, 20.0f)
                    close()
                    moveTo(20.0f, 16.0f)
                    verticalLineTo(4.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineTo(9.0f)
                    curveTo(7.9f, 2.0f, 7.0f, 2.9f, 7.0f, 4.0f)
                    verticalLineToRelative(12.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(9.0f)
                    curveTo(19.1f, 18.0f, 20.0f, 17.1f, 20.0f, 16.0f)
                    close()
                    moveTo(18.0f, 16.0f)
                    horizontalLineTo(9.0f)
                    verticalLineTo(4.0f)
                    horizontalLineToRelative(9.0f)
                    verticalLineTo(16.0f)
                    close()
                }
            }
            _contentCopy = icon
            return icon
        }

    private var _currencyExchange: ImageVector? = null
    val CurrencyExchange: ImageVector
        get() {
            _currencyExchange?.let { return it }
            val icon = materialIcon(name = "Rounded.CurrencyExchange") {
                materialPath {
                    moveTo(12.0f, 23.0f)
                    curveToRelative(5.7f, 0.0f, 10.39f, -4.34f, 10.95f, -9.9f)
                    curveToRelative(0.06f, -0.59f, -0.41f, -1.1f, -1.0f, -1.1f)
                    curveToRelative(-0.51f, 0.0f, -0.94f, 0.38f, -0.99f, 0.88f)
                    curveTo(20.52f, 17.44f, 16.67f, 21.0f, 12.0f, 21.0f)
                    curveToRelative(-3.12f, 0.0f, -5.87f, -1.59f, -7.48f, -4.0f)
                    lineTo(6.0f, 17.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineTo(2.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    lineToRelative(0.0f, -1.67f)
                    curveTo(4.99f, 21.15f, 8.28f, 23.0f, 12.0f, 23.0f)
                    close()
                    moveTo(12.0f, 1.0f)
                    curveTo(6.3f, 1.0f, 1.61f, 5.34f, 1.05f, 10.9f)
                    curveTo(1.0f, 11.49f, 1.46f, 12.0f, 2.05f, 12.0f)
                    curveToRelative(0.51f, 0.0f, 0.94f, -0.38f, 0.99f, -0.88f)
                    curveTo(3.48f, 6.56f, 7.33f, 3.0f, 12.0f, 3.0f)
                    curveToRelative(3.12f, 0.0f, 5.87f, 1.59f, 7.48f, 4.0f)
                    lineTo(18.0f, 7.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(4.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineTo(4.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
                    lineToRelative(0.0f, 1.67f)
                    curveTo(19.01f, 2.85f, 15.72f, 1.0f, 12.0f, 1.0f)
                    close()
                    moveTo(11.12f, 5.88f)
                    curveTo(11.12f, 5.39f, 11.52f, 5.0f, 12.0f, 5.0f)
                    reflectiveCurveToRelative(0.88f, 0.39f, 0.88f, 0.88f)
                    lineToRelative(0.0f, 0.37f)
                    curveToRelative(1.07f, 0.19f, 1.75f, 0.76f, 2.16f, 1.3f)
                    curveToRelative(0.34f, 0.44f, 0.16f, 1.08f, -0.36f, 1.3f)
                    curveTo(14.32f, 9.0f, 13.9f, 8.88f, 13.66f, 8.57f)
                    curveToRelative(-0.28f, -0.38f, -0.78f, -0.77f, -1.6f, -0.77f)
                    curveToRelative(-0.7f, 0.0f, -1.81f, 0.37f, -1.81f, 1.39f)
                    curveToRelative(0.0f, 0.95f, 0.86f, 1.31f, 2.64f, 1.9f)
                    curveToRelative(2.4f, 0.83f, 3.01f, 2.05f, 3.01f, 3.45f)
                    curveToRelative(0.0f, 2.62f, -2.5f, 3.13f, -3.02f, 3.22f)
                    lineToRelative(0.0f, 0.37f)
                    curveToRelative(0.0f, 0.48f, -0.39f, 0.88f, -0.88f, 0.88f)
                    reflectiveCurveToRelative(-0.88f, -0.39f, -0.88f, -0.88f)
                    lineToRelative(0.0f, -0.42f)
                    curveToRelative(-0.63f, -0.15f, -1.93f, -0.61f, -2.69f, -2.1f)
                    curveToRelative(-0.23f, -0.44f, 0.03f, -1.02f, 0.49f, -1.2f)
                    curveToRelative(0.41f, -0.16f, 0.9f, -0.01f, 1.11f, 0.38f)
                    curveToRelative(0.32f, 0.61f, 0.95f, 1.37f, 2.12f, 1.37f)
                    curveToRelative(0.93f, 0.0f, 1.98f, -0.48f, 1.98f, -1.61f)
                    curveToRelative(0.0f, -0.96f, -0.7f, -1.46f, -2.28f, -2.03f)
                    curveToRelative(-1.1f, -0.39f, -3.35f, -1.03f, -3.35f, -3.31f)
                    curveToRelative(0.0f, -0.1f, 0.01f, -2.4f, 2.62f, -2.96f)
                    lineTo(11.12f, 5.88f)
                    close()
                }
            }
            _currencyExchange = icon
            return icon
        }

    private var _deleteOutline: ImageVector? = null
    val DeleteOutline: ImageVector
        get() {
            _deleteOutline?.let { return it }
            val icon = materialIcon(name = "Rounded.DeleteOutline") {
                materialPath {
                    moveTo(6.0f, 19.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(8.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    lineTo(18.0f, 9.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    lineTo(8.0f, 7.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(10.0f)
                    close()
                    moveTo(9.0f, 9.0f)
                    horizontalLineToRelative(6.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    verticalLineToRelative(8.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    lineTo(9.0f, 19.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineToRelative(-8.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    close()
                    moveTo(15.5f, 4.0f)
                    lineToRelative(-0.71f, -0.71f)
                    curveToRelative(-0.18f, -0.18f, -0.44f, -0.29f, -0.7f, -0.29f)
                    lineTo(9.91f, 3.0f)
                    curveToRelative(-0.26f, 0.0f, -0.52f, 0.11f, -0.7f, 0.29f)
                    lineTo(8.5f, 4.0f)
                    lineTo(6.0f, 4.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(12.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-2.5f)
                    close()
                }
            }
            _deleteOutline = icon
            return icon
        }

    private var _deleteSweep: ImageVector? = null
    val DeleteSweep: ImageVector
        get() {
            _deleteSweep?.let { return it }
            val icon = materialIcon(name = "Rounded.DeleteSweep") {
                materialPath {
                    moveTo(16.0f, 16.0f)
                    horizontalLineToRelative(2.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    horizontalLineToRelative(-2.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
                    close()
                    moveTo(16.0f, 8.0f)
                    horizontalLineToRelative(5.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    horizontalLineToRelative(-5.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
                    close()
                    moveTo(16.0f, 12.0f)
                    horizontalLineToRelative(4.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
                    horizontalLineToRelative(-4.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
                    close()
                    moveTo(3.0f, 18.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(6.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    lineTo(13.0f, 8.0f)
                    lineTo(3.0f, 8.0f)
                    verticalLineToRelative(10.0f)
                    close()
                    moveTo(13.0f, 5.0f)
                    horizontalLineToRelative(-2.0f)
                    lineToRelative(-0.71f, -0.71f)
                    curveToRelative(-0.18f, -0.18f, -0.44f, -0.29f, -0.7f, -0.29f)
                    lineTo(6.41f, 4.0f)
                    curveToRelative(-0.26f, 0.0f, -0.52f, 0.11f, -0.7f, 0.29f)
                    lineTo(5.0f, 5.0f)
                    lineTo(3.0f, 5.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(10.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    close()
                }
            }
            _deleteSweep = icon
            return icon
        }

    private var _expandLess: ImageVector? = null
    val ExpandLess: ImageVector
        get() {
            _expandLess?.let { return it }
            val icon = materialIcon(name = "Rounded.ExpandLess") {
                materialPath {
                    moveTo(11.29f, 8.71f)
                    lineTo(6.7f, 13.3f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
                    lineTo(12.0f, 10.83f)
                    lineToRelative(3.88f, 3.88f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
                    lineTo(12.7f, 8.71f)
                    curveToRelative(-0.38f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
                    close()
                }
            }
            _expandLess = icon
            return icon
        }

    private var _expandMore: ImageVector? = null
    val ExpandMore: ImageVector
        get() {
            _expandMore?.let { return it }
            val icon = materialIcon(name = "Rounded.ExpandMore") {
                materialPath {
                    moveTo(15.88f, 9.29f)
                    lineTo(12.0f, 13.17f)
                    lineTo(8.12f, 9.29f)
                    curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
                    lineToRelative(4.59f, 4.59f)
                    curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
                    lineToRelative(4.59f, -4.59f)
                    curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
                    curveToRelative(-0.39f, -0.38f, -1.03f, -0.39f, -1.42f, 0.0f)
                    close()
                }
            }
            _expandMore = icon
            return icon
        }

    private var _functions: ImageVector? = null
    val Functions: ImageVector
        get() {
            _functions?.let { return it }
            val icon = materialIcon(name = "Rounded.Functions") {
                materialPath {
                    moveTo(16.5f, 4.0f)
                    horizontalLineTo(7.56f)
                    curveTo(6.7f, 4.0f, 6.0f, 4.7f, 6.0f, 5.56f)
                    curveToRelative(0.0f, 0.28f, 0.12f, 0.55f, 0.32f, 0.74f)
                    lineTo(12.5f, 12.0f)
                    lineToRelative(-6.18f, 5.7f)
                    curveToRelative(-0.2f, 0.19f, -0.32f, 0.46f, -0.32f, 0.74f)
                    curveTo(6.0f, 19.3f, 6.7f, 20.0f, 7.56f, 20.0f)
                    horizontalLineToRelative(8.94f)
                    curveToRelative(0.83f, 0.0f, 1.5f, -0.67f, 1.5f, -1.5f)
                    reflectiveCurveToRelative(-0.67f, -1.5f, -1.5f, -1.5f)
                    horizontalLineTo(11.0f)
                    lineToRelative(3.59f, -3.59f)
                    curveToRelative(0.78f, -0.78f, 0.78f, -2.05f, 0.0f, -2.83f)
                    lineTo(11.0f, 7.0f)
                    horizontalLineToRelative(5.5f)
                    curveToRelative(0.83f, 0.0f, 1.5f, -0.67f, 1.5f, -1.5f)
                    reflectiveCurveTo(17.33f, 4.0f, 16.5f, 4.0f)
                    close()
                }
            }
            _functions = icon
            return icon
        }

    private var _gridOn: ImageVector? = null
    val GridOn: ImageVector
        get() {
            _gridOn?.let { return it }
            val icon = materialIcon(name = "Rounded.GridOn") {
                materialPath {
                    moveTo(20.0f, 2.0f)
                    lineTo(4.0f, 2.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(16.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    lineTo(22.0f, 4.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(8.0f, 20.0f)
                    lineTo(5.0f, 20.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineToRelative(-3.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(4.0f)
                    close()
                    moveTo(8.0f, 14.0f)
                    lineTo(4.0f, 14.0f)
                    verticalLineToRelative(-4.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(4.0f)
                    close()
                    moveTo(8.0f, 8.0f)
                    lineTo(4.0f, 8.0f)
                    lineTo(4.0f, 5.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(3.0f)
                    verticalLineToRelative(4.0f)
                    close()
                    moveTo(14.0f, 20.0f)
                    horizontalLineToRelative(-4.0f)
                    verticalLineToRelative(-4.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(4.0f)
                    close()
                    moveTo(14.0f, 14.0f)
                    horizontalLineToRelative(-4.0f)
                    verticalLineToRelative(-4.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(4.0f)
                    close()
                    moveTo(14.0f, 8.0f)
                    horizontalLineToRelative(-4.0f)
                    lineTo(10.0f, 4.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(4.0f)
                    close()
                    moveTo(19.0f, 20.0f)
                    horizontalLineToRelative(-3.0f)
                    verticalLineToRelative(-4.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(3.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    close()
                    moveTo(20.0f, 14.0f)
                    horizontalLineToRelative(-4.0f)
                    verticalLineToRelative(-4.0f)
                    horizontalLineToRelative(4.0f)
                    verticalLineToRelative(4.0f)
                    close()
                    moveTo(20.0f, 8.0f)
                    horizontalLineToRelative(-4.0f)
                    lineTo(16.0f, 4.0f)
                    horizontalLineToRelative(3.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    verticalLineToRelative(3.0f)
                    close()
                }
            }
            _gridOn = icon
            return icon
        }

    private var _history: ImageVector? = null
    val History: ImageVector
        get() {
            _history?.let { return it }
            val icon = materialIcon(name = "Rounded.History") {
                materialPath {
                    moveTo(13.26f, 3.0f)
                    curveTo(8.17f, 2.86f, 4.0f, 6.95f, 4.0f, 12.0f)
                    lineTo(2.21f, 12.0f)
                    curveToRelative(-0.45f, 0.0f, -0.67f, 0.54f, -0.35f, 0.85f)
                    lineToRelative(2.79f, 2.8f)
                    curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0.0f)
                    lineToRelative(2.79f, -2.8f)
                    curveToRelative(0.31f, -0.31f, 0.09f, -0.85f, -0.36f, -0.85f)
                    lineTo(6.0f, 12.0f)
                    curveToRelative(0.0f, -3.9f, 3.18f, -7.05f, 7.1f, -7.0f)
                    curveToRelative(3.72f, 0.05f, 6.85f, 3.18f, 6.9f, 6.9f)
                    curveToRelative(0.05f, 3.91f, -3.1f, 7.1f, -7.0f, 7.1f)
                    curveToRelative(-1.61f, 0.0f, -3.1f, -0.55f, -4.28f, -1.48f)
                    curveToRelative(-0.4f, -0.31f, -0.96f, -0.28f, -1.32f, 0.08f)
                    curveToRelative(-0.42f, 0.42f, -0.39f, 1.13f, 0.08f, 1.49f)
                    curveTo(9.0f, 20.29f, 10.91f, 21.0f, 13.0f, 21.0f)
                    curveToRelative(5.05f, 0.0f, 9.14f, -4.17f, 9.0f, -9.26f)
                    curveToRelative(-0.13f, -4.69f, -4.05f, -8.61f, -8.74f, -8.74f)
                    close()
                    moveTo(12.75f, 8.0f)
                    curveToRelative(-0.41f, 0.0f, -0.75f, 0.34f, -0.75f, 0.75f)
                    verticalLineToRelative(3.68f)
                    curveToRelative(0.0f, 0.35f, 0.19f, 0.68f, 0.49f, 0.86f)
                    lineToRelative(3.12f, 1.85f)
                    curveToRelative(0.36f, 0.21f, 0.82f, 0.09f, 1.03f, -0.26f)
                    curveToRelative(0.21f, -0.36f, 0.09f, -0.82f, -0.26f, -1.03f)
                    lineToRelative(-2.88f, -1.71f)
                    verticalLineToRelative(-3.4f)
                    curveToRelative(0.0f, -0.4f, -0.34f, -0.74f, -0.75f, -0.74f)
                    close()
                }
            }
            _history = icon
            return icon
        }

    private var _memory: ImageVector? = null
    val Memory: ImageVector
        get() {
            _memory?.let { return it }
            val icon = materialIcon(name = "Rounded.Memory") {
                materialPath {
                    moveTo(14.0f, 9.0f)
                    horizontalLineToRelative(-4.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(4.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineToRelative(-4.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    close()
                    moveTo(13.0f, 13.0f)
                    horizontalLineToRelative(-2.0f)
                    verticalLineToRelative(-2.0f)
                    horizontalLineToRelative(2.0f)
                    verticalLineToRelative(2.0f)
                    close()
                    moveTo(21.0f, 10.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-1.0f)
                    lineTo(19.0f, 7.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    horizontalLineToRelative(-2.0f)
                    lineTo(15.0f, 4.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(1.0f)
                    horizontalLineToRelative(-2.0f)
                    lineTo(11.0f, 4.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(1.0f)
                    lineTo(7.0f, 5.0f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(2.0f)
                    lineTo(4.0f, 9.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(1.0f)
                    verticalLineToRelative(2.0f)
                    lineTo(4.0f, 13.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(1.0f)
                    verticalLineToRelative(2.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(2.0f)
                    verticalLineToRelative(1.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineToRelative(-1.0f)
                    horizontalLineToRelative(2.0f)
                    verticalLineToRelative(1.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineToRelative(-1.0f)
                    horizontalLineToRelative(2.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineToRelative(-2.0f)
                    horizontalLineToRelative(1.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-1.0f)
                    verticalLineToRelative(-2.0f)
                    horizontalLineToRelative(1.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    close()
                    moveTo(16.0f, 17.0f)
                    lineTo(8.0f, 17.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
                    lineTo(7.0f, 8.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(8.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    verticalLineToRelative(8.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    close()
                }
            }
            _memory = icon
            return icon
        }

    private var _pushPin: ImageVector? = null
    val PushPin: ImageVector
        get() {
            _pushPin?.let { return it }
            val icon = materialIcon(name = "Rounded.PushPin") {
                materialPath(pathFillType = PathFillType.EvenOdd) {
                    moveTo(19.0f, 12.87f)
                    curveToRelative(0.0f, -0.47f, -0.34f, -0.85f, -0.8f, -0.98f)
                    curveTo(16.93f, 11.54f, 16.0f, 10.38f, 16.0f, 9.0f)
                    verticalLineTo(4.0f)
                    lineToRelative(1.0f, 0.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineTo(7.0f)
                    curveTo(6.45f, 2.0f, 6.0f, 2.45f, 6.0f, 3.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    lineToRelative(1.0f, 0.0f)
                    verticalLineToRelative(5.0f)
                    curveToRelative(0.0f, 1.38f, -0.93f, 2.54f, -2.2f, 2.89f)
                    curveTo(5.34f, 12.02f, 5.0f, 12.4f, 5.0f, 12.87f)
                    verticalLineTo(13.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(4.98f)
                    lineTo(11.0f, 21.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    lineToRelative(-0.02f, -7.0f)
                    horizontalLineTo(18.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineTo(12.87f)
                    close()
                }
            }
            _pushPin = icon
            return icon
        }

    private var _restartAlt: ImageVector? = null
    val RestartAlt: ImageVector
        get() {
            _restartAlt?.let { return it }
            val icon = materialIcon(name = "Rounded.RestartAlt") {
                materialPath {
                    moveTo(12.0f, 5.0f)
                    verticalLineTo(3.21f)
                    curveToRelative(0.0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                    lineTo(8.35f, 5.65f)
                    curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0.0f, 0.71f)
                    lineToRelative(2.79f, 2.79f)
                    curveTo(11.46f, 9.46f, 12.0f, 9.24f, 12.0f, 8.79f)
                    verticalLineTo(7.0f)
                    curveToRelative(3.31f, 0.0f, 6.0f, 2.69f, 6.0f, 6.0f)
                    curveToRelative(0.0f, 2.72f, -1.83f, 5.02f, -4.31f, 5.75f)
                    curveTo(13.27f, 18.87f, 13.0f, 19.27f, 13.0f, 19.7f)
                    verticalLineToRelative(0.0f)
                    curveToRelative(0.0f, 0.65f, 0.62f, 1.16f, 1.25f, 0.97f)
                    curveTo(17.57f, 19.7f, 20.0f, 16.64f, 20.0f, 13.0f)
                    curveTo(20.0f, 8.58f, 16.42f, 5.0f, 12.0f, 5.0f)
                    close()
                }
                materialPath {
                    moveTo(6.0f, 13.0f)
                    curveToRelative(0.0f, -1.34f, 0.44f, -2.58f, 1.19f, -3.59f)
                    curveToRelative(0.3f, -0.4f, 0.26f, -0.95f, -0.09f, -1.31f)
                    lineToRelative(0.0f, 0.0f)
                    curveTo(6.68f, 7.68f, 5.96f, 7.72f, 5.6f, 8.2f)
                    curveTo(4.6f, 9.54f, 4.0f, 11.2f, 4.0f, 13.0f)
                    curveToRelative(0.0f, 3.64f, 2.43f, 6.7f, 5.75f, 7.67f)
                    curveTo(10.38f, 20.86f, 11.0f, 20.35f, 11.0f, 19.7f)
                    verticalLineToRelative(0.0f)
                    curveToRelative(0.0f, -0.43f, -0.27f, -0.83f, -0.69f, -0.95f)
                    curveTo(7.83f, 18.02f, 6.0f, 15.72f, 6.0f, 13.0f)
                    close()
                }
            }
            _restartAlt = icon
            return icon
        }

    private var _swapHoriz: ImageVector? = null
    val SwapHoriz: ImageVector
        get() {
            _swapHoriz?.let { return it }
            val icon = materialIcon(name = "Rounded.SwapHoriz") {
                materialPath {
                    moveTo(6.14f, 11.86f)
                    lineToRelative(-2.78f, 2.79f)
                    curveToRelative(-0.19f, 0.2f, -0.19f, 0.51f, 0.0f, 0.71f)
                    lineToRelative(2.78f, 2.79f)
                    curveToRelative(0.31f, 0.32f, 0.85f, 0.09f, 0.85f, -0.35f)
                    lineTo(6.99f, 16.0f)
                    lineTo(13.0f, 16.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    lineTo(6.99f, 14.0f)
                    verticalLineToRelative(-1.79f)
                    curveToRelative(0.0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                    close()
                    moveTo(20.65f, 8.65f)
                    lineToRelative(-2.78f, -2.79f)
                    curveToRelative(-0.31f, -0.32f, -0.85f, -0.09f, -0.85f, 0.35f)
                    lineTo(17.02f, 8.0f)
                    lineTo(11.0f, 8.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(6.01f)
                    verticalLineToRelative(1.79f)
                    curveToRelative(0.0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
                    lineToRelative(2.78f, -2.79f)
                    curveToRelative(0.2f, -0.19f, 0.2f, -0.51f, 0.01f, -0.7f)
                    close()
                }
            }
            _swapHoriz = icon
            return icon
        }

    private var _swapVert: ImageVector? = null
    val SwapVert: ImageVector
        get() {
            _swapVert?.let { return it }
            val icon = materialIcon(name = "Rounded.SwapVert") {
                materialPath {
                    moveTo(16.0f, 17.01f)
                    verticalLineTo(11.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(6.01f)
                    horizontalLineToRelative(-1.79f)
                    curveToRelative(-0.45f, 0.0f, -0.67f, 0.54f, -0.35f, 0.85f)
                    lineToRelative(2.79f, 2.78f)
                    curveToRelative(0.2f, 0.19f, 0.51f, 0.19f, 0.71f, 0.0f)
                    lineToRelative(2.79f, -2.78f)
                    curveToRelative(0.32f, -0.31f, 0.09f, -0.85f, -0.35f, -0.85f)
                    horizontalLineTo(16.0f)
                    close()
                    moveTo(8.65f, 3.35f)
                    lineTo(5.86f, 6.14f)
                    curveToRelative(-0.32f, 0.31f, -0.1f, 0.85f, 0.35f, 0.85f)
                    horizontalLineTo(8.0f)
                    verticalLineTo(13.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineTo(6.99f)
                    horizontalLineToRelative(1.79f)
                    curveToRelative(0.45f, 0.0f, 0.67f, -0.54f, 0.35f, -0.85f)
                    lineTo(9.35f, 3.35f)
                    curveToRelative(-0.19f, -0.19f, -0.51f, -0.19f, -0.7f, 0.0f)
                    close()
                }
            }
            _swapVert = icon
            return icon
        }

    private var _terminal: ImageVector? = null
    val Terminal: ImageVector
        get() {
            _terminal?.let { return it }
            val icon = materialIcon(name = "Rounded.Terminal") {
                materialPath {
                    moveTo(20.0f, 4.0f)
                    horizontalLineTo(4.0f)
                    curveTo(2.89f, 4.0f, 2.0f, 4.9f, 2.0f, 6.0f)
                    verticalLineToRelative(12.0f)
                    curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 2.0f, 2.0f)
                    horizontalLineToRelative(16.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(6.0f)
                    curveTo(22.0f, 4.9f, 21.11f, 4.0f, 20.0f, 4.0f)
                    close()
                    moveTo(20.0f, 18.0f)
                    horizontalLineTo(4.0f)
                    verticalLineTo(8.0f)
                    horizontalLineToRelative(16.0f)
                    verticalLineTo(18.0f)
                    close()
                    moveTo(12.0f, 16.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    horizontalLineToRelative(4.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    horizontalLineToRelative(-4.0f)
                    curveTo(12.45f, 17.0f, 12.0f, 16.55f, 12.0f, 16.0f)
                    close()
                    moveTo(6.79f, 9.71f)
                    curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
                    lineToRelative(2.59f, 2.59f)
                    curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0.0f, 1.41f)
                    lineToRelative(-2.59f, 2.59f)
                    curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0.0f)
                    curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0.0f, -1.41f)
                    lineTo(8.67f, 13.0f)
                    lineToRelative(-1.88f, -1.88f)
                    curveTo(6.4f, 10.73f, 6.4f, 10.1f, 6.79f, 9.71f)
                    close()
                }
            }
            _terminal = icon
            return icon
        }

    private var _tune: ImageVector? = null
    val Tune: ImageVector
        get() {
            _tune?.let { return it }
            val icon = materialIcon(name = "Rounded.Tune") {
                materialPath {
                    moveTo(3.0f, 18.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(5.0f)
                    verticalLineToRelative(-2.0f)
                    lineTo(4.0f, 17.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    close()
                    moveTo(3.0f, 6.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(9.0f)
                    lineTo(13.0f, 5.0f)
                    lineTo(4.0f, 5.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    close()
                    moveTo(13.0f, 20.0f)
                    verticalLineToRelative(-1.0f)
                    horizontalLineToRelative(7.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-7.0f)
                    verticalLineToRelative(-1.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
                    close()
                    moveTo(7.0f, 10.0f)
                    verticalLineToRelative(1.0f)
                    lineTo(4.0f, 11.0f)
                    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                    reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
                    horizontalLineToRelative(3.0f)
                    verticalLineToRelative(1.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
                    verticalLineToRelative(-4.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
                    close()
                    moveTo(21.0f, 12.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-9.0f)
                    verticalLineToRelative(2.0f)
                    horizontalLineToRelative(9.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    close()
                    moveTo(16.0f, 9.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    lineTo(17.0f, 7.0f)
                    horizontalLineToRelative(3.0f)
                    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                    horizontalLineToRelative(-3.0f)
                    lineTo(17.0f, 4.0f)
                    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                    reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
                    verticalLineToRelative(4.0f)
                    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                    close()
                }
            }
            _tune = icon
            return icon
        }

}
