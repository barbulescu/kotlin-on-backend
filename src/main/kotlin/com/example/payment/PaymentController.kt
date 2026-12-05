package com.example.payment

import com.example.payment.PaymentResult.*   // nested cases, unqualified
import org.springframework.http.HttpStatus.PAYMENT_REQUIRED
import org.springframework.http.ResponseEntity
import org.springframework.http.ResponseEntity.badRequest
import org.springframework.http.ResponseEntity.noContent
import org.springframework.http.ResponseEntity.ok
import org.springframework.http.ResponseEntity.status
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal

// Slide "Sealed results: exhaustive when"
sealed interface PaymentResult {
    data class Ok(val id: PaymentId) : PaymentResult
    data object InsufficientFunds : PaymentResult
    data class Rejected(val reason: String) : PaymentResult
}

fun PaymentResult.toResponse(): ResponseEntity<Any> = when (this) {
    is Ok -> ok(id)
    InsufficientFunds -> status(PAYMENT_REQUIRED).build()
    is Rejected -> badRequest().body(reason)
}

data class ChargeRequest(val customer: CustomerId, val amount: BigDecimal)

@RestController
class PaymentController(private val payments: Payments) {

    @PostMapping("/payments")
    fun charge(@RequestBody request: ChargeRequest): ResponseEntity<Any> =
        payments.charge(request.customer, request.amount).toResponse()

    // Value classes as @PathVariable and @RequestParam
    @PostMapping("/payments/{payment}/refund")
    fun refund(@PathVariable payment: PaymentId, @RequestParam customer: CustomerId): ResponseEntity<Void> {
        payments.refund(customer, payment)   // refund(payment, customer) would not compile
        return noContent().build()
    }
}
