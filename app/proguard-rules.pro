# 本项目没有反射调用，R8 默认配置足够；这里只保留 Compose 相关注解
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-dontwarn androidx.compose.**
-keep class com.smaki.liquidappops.service.** { *; }