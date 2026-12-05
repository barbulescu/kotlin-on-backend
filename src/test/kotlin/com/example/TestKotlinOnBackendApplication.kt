package com.example

import org.springframework.boot.fromApplication
import org.springframework.boot.with

/** `./gradlew bootTestRun`: the app on port 8080 with PostgreSQL in a container. */
fun main(args: Array<String>) {
    fromApplication<KotlinOnBackendApplication>().with(TestcontainersConfiguration::class).run(*args)
}
