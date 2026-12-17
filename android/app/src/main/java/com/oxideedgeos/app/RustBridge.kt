package com.oxideedgeos.app

object RustBridge {
    init { System.loadLibrary("oxide_edge_os") }
    external fun nativeVersion(): String
    external fun nativeSlogan(): String
    external fun nativeSystemInfo(device: String, android: String, sdk: String, abi: String, packageName: String, workspace: String): String
    external fun nativeListFiles(root: String): String
    external fun nativeCreateFile(root: String, name: String): Boolean

    external fun nativeRegisterApp(id: String, name: String, packageName: String, installed: Boolean, systemApp: Boolean): Boolean
    external fun nativeRequestAppOperation(id: String, operation: String): Boolean
    external fun nativeListApps(): String
    external fun nativeValidateWasm(path: String): String
    external fun nativeInspectOxidePackage(path: String): String
    external fun nativeInstallOxidePackage(source: String, appsDirectory: String, trustStore: String, approvedPermissions: String): String
    external fun nativePublisherFingerprint(publicKeyHex: String): String
    external fun nativeTrustPublisher(path: String, publicKeyHex: String, expectedFingerprint: String): String
    external fun nativeListTrustedPublishers(path: String): String
    external fun nativeRevokePublisher(path: String, fingerprint: String): Boolean

    external fun nativeLoadSettings(path: String): String
    external fun nativeSetSetting(path: String, key: String, value: String): Boolean
    external fun nativeSetTheme(path: String, name: String): Boolean

    external fun nativeOpenWindow(id: String, title: String, x: Int, y: Int, width: Int, height: Int): Boolean
    external fun nativeWindowAction(id: String, action: String, screenWidth: Int, screenHeight: Int): Boolean
    external fun nativeListWindows(): String

    external fun nativePushNotification(title: String, message: String, level: String): Long
    external fun nativeListNotifications(): String
    external fun nativeMarkNotificationRead(id: Long): Boolean
    external fun nativeDismissNotification(id: Long): Boolean
}
