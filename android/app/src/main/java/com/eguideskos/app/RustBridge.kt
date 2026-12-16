package com.eguideskos.app

object RustBridge {
    init { System.loadLibrary("egui_desk_os") }
    external fun nativeVersion(): String
    external fun nativeListFiles(root: String): String
    external fun nativeListDirectory(root: String, path: String): String
    external fun nativeCreateFile(root: String, name: String): Boolean
    external fun nativeReadFile(root: String, path: String): String
    external fun nativeWriteFile(root: String, path: String, contents: String): Boolean
    external fun nativeDeleteFile(root: String, path: String): Boolean
    external fun nativeCreateDirectory(root: String, path: String): Boolean
    external fun nativeRename(root: String, source: String, destination: String): Boolean
}
