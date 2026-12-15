# SQLCipher lädt seine Klassen per JNI, R8 sieht die Aufrufe nicht
-keep class net.zetetic.database.** { *; }

# Ktor und OkHttp verweisen auf optionale Klassen, die es auf Android nicht gibt
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Zeilennummern in Stacktraces behalten, Dateinamen nicht
-keepattributes LineNumberTable
-renamesourcefileattribute x
