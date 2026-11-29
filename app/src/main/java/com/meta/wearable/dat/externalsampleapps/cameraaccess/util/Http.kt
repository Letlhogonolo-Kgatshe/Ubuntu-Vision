package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

/**
 * One web client for the whole app (TODO_NEXT §6). Each feature still sets its own timeouts with
 * `Http.shared.newBuilder()…build()`, but every client made that way shares this one's connection pool, threads and
 * DNS cache, so connections to the same servers are reused and the app keeps one set of OkHttp threads instead of a
 * dozen.
 */
object Http {
    val shared: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
}
