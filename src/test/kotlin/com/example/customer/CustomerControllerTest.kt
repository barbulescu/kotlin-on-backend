package com.example.customer

import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import org.junit.jupiter.api.Test
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

// Slide "Tests: low risk, high learning": a web slice, no database
@WebMvcTest(CustomerController::class)
class CustomerControllerTest(
    val mockMvc: MockMvc,
    @MockkBean val repository: CustomerRepository,
    @MockkBean val customers: CustomerService,
    @MockkBean val csv: CustomerCsv,
) {
    @Test
    fun `returns 404 when customer does not exist`() {
        every { repository.findByIdOrNull(42) } returns null

        mockMvc.get("/customers/42")
            .andExpect { status { isNotFound() } }
    }

    @Test
    fun `creates a customer`() {
        every { customers.create(NewCustomer("Ada")) } returns CustomerDto(id = 1, name = "Ada")

        mockMvc.post("/customers") {
            contentType = APPLICATION_JSON
            content = """{ "name": "Ada" }"""
        }.andExpect {
            status { isCreated() }
            jsonPath("$.name") { value("Ada") }
        }
    }
}
