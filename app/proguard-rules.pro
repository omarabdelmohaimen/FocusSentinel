# FocusSentinel ProGuard rules

-keep class com.focus_sentinel.app.data.entity.** { *; }
-keep class com.focus_sentinel.app.domain.model.** { *; }
-keep class com.focus_sentinel.app.ui.session.SessionViewModel { *; }
-keep class com.focus_sentinel.app.service.MonitoringService { *; }
-keep class com.focus_sentinel.app.receiver.** { *; }
-keep class com.focus_sentinel.app.widget.** { *; }
-keep class com.focus_sentinel.app.tile.** { *; }

# Room
-keep class androidx.room.** { *; }
-keep class androidx.sqlite.db.** { *; }

# CameraX
-keep class androidx.camera.** { *; }

# TensorFlow Lite
-keep class org.tensorflow.** { *; }
-keep class com.google.protobuf.** { *; }

# Compose
-keep class androidx.compose.** { *; }

-dontwarn androidx.camera.**
-dontwarn org.tensorflow.**
-dontwarn com.google.protobuf.**
