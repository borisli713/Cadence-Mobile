# Keep Firebase & data classes
-keepattributes *Annotation*

# Keep Glance AppWidget ActionCallback zero-argument constructors
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
