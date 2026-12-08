package io.github.aumohsin99.bayan.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

/** Production HTTP client on Android (OkHttp engine). */
fun androidHttpClient(): HttpClient = createHttpClient(OkHttp.create())
