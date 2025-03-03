package com.supernova.ktorsheet.annotations

/**
 * Annotation to specify parameters for sheet operations
 */
@MustBeDocumented
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class SheetParams(
    val rawQuery: String = "",
    val range: String = "",
    val headers: Int = -1
) 