package com.supernova.ktorsheet.annotations

/**
 * Annotation to mark a function as a read operation on a sheet
 */
@MustBeDocumented
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Read(
    val sheet: String
)