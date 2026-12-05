package com.example.payment

import org.springframework.boot.context.properties.ConfigurationProperties
import java.math.BigDecimal
import java.net.URI
import java.time.Duration
import java.util.UUID

// Slide "Value classes: type-safe IDs"
@JvmInline value class CustomerId(val value: String)
@JvmInline value class PaymentId(val value: String)

// Slide "Type-safe configuration". No api-key outside the dev profile → the app fails at startup.
@ConfigurationProperties("app.payments")
data class PaymentProperties(
    val baseUrl: URI,
    val timeout: Duration = Duration.ofSeconds(5),
    val retries: Int = 3,
    val apiKey: String,
)

interface Payments {
    fun charge(customer: CustomerId, amount: BigDecimal): PaymentResult
    fun refund(customer: CustomerId, payment: PaymentId)
}

/** In-memory payments for the dev profile: above 1000 is too much, zero or less is rejected. */
class FakePayments : Payments {

    override fun charge(customer: CustomerId, amount: BigDecimal): PaymentResult = when {
        amount <= BigDecimal.ZERO -> PaymentResult.Rejected("amount must be positive")
        amount > BigDecimal(1000) -> PaymentResult.InsufficientFunds
        else -> PaymentResult.Ok(PaymentId("p-${UUID.randomUUID()}"))
    }

    override fun refund(customer: CustomerId, payment: PaymentId) {}
}

/** Registered outside the dev profile; the real provider call is not part of this demo. */
class StripePayments(private val properties: PaymentProperties) : Payments {

    override fun charge(customer: CustomerId, amount: BigDecimal): PaymentResult =
        TODO("call the provider at ${properties.baseUrl}")

    override fun refund(customer: CustomerId, payment: PaymentId): Unit =
        TODO("call the provider at ${properties.baseUrl}")
}
