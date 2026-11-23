package com.example.frontend.network

/*
 * Dirección del backend (Spring Boot, puerto 8080).
 *
 *  - Emulador de Android Studio: "http://10.0.2.2:8080/"
 *    (10.0.2.2 es la forma en que el emulador llega al "localhost" del PC).
 *  - Celular real conectado al mismo wifi que el PC: la IP del PC, por ejemplo
 *    "http://192.168.1.20:8080/"  (se ve con el comando ipconfig -> "Dirección IPv4").
 *
 * La dirección siempre debe terminar en "/".
 * Si cambias a la IP del PC, agrégala también en res/xml/network_security_config.xml
 * (ahí se autoriza HTTP sin cifrar solo para el backend de desarrollo).
 */
object ApiConfig {
    const val BASE_URL = "http://10.0.2.2:8080/"
}
