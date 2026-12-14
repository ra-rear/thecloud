# Keep protobuf-javalite message fields accessed reflectively by MessageSchema
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
}
-dontwarn com.google.protobuf.**

# Keep Android 16+ Live Update reflective methods on NotificationCompat.Builder and Notification.Builder
-keepclassmembers class androidx.core.app.NotificationCompat$Builder {
    public androidx.core.app.NotificationCompat$Builder setRequestPromotedOngoing(boolean);
    public androidx.core.app.NotificationCompat$Builder setShortCriticalText(java.lang.CharSequence);
}

# Google Tink / AndroidX Security compile-only annotations
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.checkerframework.**

# Keep the WebView JavaScript bridge used by the G-photos editor (called as CloudEdit.onEditedImage)
-keepclassmembers class com.reiux.lumen.ui.components.GPhotosEditBridge {
    public void onEditedImage(java.lang.String);
}
