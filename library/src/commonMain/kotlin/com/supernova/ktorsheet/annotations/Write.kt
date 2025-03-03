package com.supernova.ktorsheet.annotations

/**
 * Annotation to mark a function as a write operation
 */
@MustBeDocumented
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Write(
    val formName: String
)