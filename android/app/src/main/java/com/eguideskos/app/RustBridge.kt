package com.eguideskos.app
object RustBridge {
    init { System.loadLibrary("egui_desk_os") }
    external fun nativeVersion(): String
    external fun nativeListFiles(root: String): String
    external fun nativeCreateFile(root: String, name: String): Boolean
}
