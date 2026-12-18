package com.xerox.os

data class GameEntry(
    val id: String,
    val title: String,
    val documentUri: String,
    val box64Preset: String = "COMPATIBILITY",
    val graphicsDriver: String = "AUTO",
    val resolution: String = "1280x720",
    val forceFullscreen: Boolean = false,
    val gameFolderUri: String = "",
    val executableRelativePath: String = "",
    val profileName: String = "COMPATIBILITY",
    val memoryProfile: String = "AUTO",
    val fpsLimit: Int = 60,
    val inputProfile: String = "TOUCH_DEFAULT"
)
