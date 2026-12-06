package com.example.customer

import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType.IDENTITY
import jakarta.persistence.Id
import org.springframework.data.jpa.repository.JpaRepository

// Slide "Pitfalls: Spring & JPA": a regular class, not a data class
@Entity
class Customer(
    var name: String,
    var email: String?,
    @Id @GeneratedValue(strategy = IDENTITY)
    var id: Long? = null,
)

interface CustomerRepository : JpaRepository<Customer, Long> {
    // Slide "Null safety meets Spring": a nullable return instead of Optional
    fun findByEmail(email: String): Customer?
}
