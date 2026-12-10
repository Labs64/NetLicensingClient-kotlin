package com.labs64.netlicensing.util

object PackageUtils {
    /** Version of the client from the jar manifest, or `unknown` when the classes are not loaded from the jar. */
    fun getImplementationVersion(): String = PackageUtils::class.java.getPackage()?.implementationVersion ?: "unknown"
}
