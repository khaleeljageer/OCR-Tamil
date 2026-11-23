package com.jskaleel.vizhi_tamil.core.model

sealed class OCRResult<out T> {
    data class Success<T>(val data: T) : OCRResult<T>()
    data class Error(val code: Int? = null, val message: String) : OCRResult<Nothing>()

    companion object {
        const val ERROR_NO_IMAGE = 1
        const val ERROR_NO_TEXT = 2
        const val ERROR_ENGINE = 3
    }
}

inline fun <I> OCRResult<I>.onSuccess(action: (I) -> Unit): OCRResult<I> {
    if (this is OCRResult.Success) action(data)
    return this
}

inline fun <I> OCRResult<I>.onError(action: (Int?, String?) -> Unit): OCRResult<I> {
    if (this is OCRResult.Error) action(code, message)
    return this
}
