package com.example.frontend.network

import com.example.frontend.session.Sesion
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/*
 * Crea una sola vez el cliente de la API (patrón Singleton, igual que AppDatabase).
 * El interceptor agrega el token JWT a cada petición: "Authorization: Bearer <token>".
 * Así el backend sabe qué usuario está llamando y con qué rol.
 */
object RetrofitClient {

    private val cliente = OkHttpClient.Builder()
        .addInterceptor { cadena ->
            val token = Sesion.token
            val peticion = if (token.isNullOrBlank()) cadena.request()
            else cadena.request().newBuilder().header("Authorization", "Bearer $token").build()
            cadena.proceed(peticion)
        }
        .connectTimeout(6, TimeUnit.SECONDS)     // si el servidor no responde, falla rápido
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())   // JSON <-> objetos Kotlin
            .build()
            .create(ApiService::class.java)
    }
}
