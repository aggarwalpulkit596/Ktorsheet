package com.supernova.ktorsheet.annotations

/**
 * To support KeyValue response format from spreadsheets
 */
@MustBeDocumented
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class KeyValue 