package com.example.payment

import org.junit.jupiter.api.Test
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

// Every PaymentResult case maps to its own status; value classes travel as plain strings
@WebMvcTest(PaymentController::class)
@Import(FakePayments::class)
class PaymentControllerTest(val mockMvc: MockMvc) {

    private fun charge(amount: String) = mockMvc.post("/payments") {
        contentType = APPLICATION_JSON
        content = """{ "customer": "c-7", "amount": $amount }"""
    }

    @Test
    fun `ok returns the payment id`() {
        charge("100").andExpect {
            status { isOk() }
            jsonPath("$") { value(org.hamcrest.Matchers.startsWith("p-")) }
        }
    }

    @Test
    fun `insufficient funds returns 402`() {
        charge("5000").andExpect { status { isPaymentRequired() } }
    }

    @Test
    fun `rejected returns 400 with the reason`() {
        charge("0").andExpect {
            status { isBadRequest() }
            content { string("amount must be positive") }
        }
    }

    @Test
    fun `refund binds value classes from path and query`() {
        mockMvc.post("/payments/p-1/refund?customer=c-7")
            .andExpect { status { isNoContent() } }
    }
}
