# R8 leaves out what the app never uses, most of all of Kotlin's own library. What Android knows by name is kept by the
# rules that aapt2 writes from the manifest. Names stay readable, so a problem report can be read.
-dontobfuscate
-keepattributes SourceFile,LineNumberTable
# Only marks for tools that read code
-dontwarn org.jetbrains.annotations.**
# Part of some foldable phones; the library looks whether they are there before it uses them
-dontwarn androidx.window.extensions.**
-dontwarn androidx.window.sidecar.**
