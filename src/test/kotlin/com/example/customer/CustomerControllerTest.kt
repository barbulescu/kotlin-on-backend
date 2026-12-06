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

// Slide "More DSLs": the MockMvc DSL in a web slice, no database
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
        val name = "Ada"
        every { customers.create(NewCustomer(name)) } returns CustomerDto(id = 1, name = name)

        // Slide "More DSLs": a string template builds the JSON
        mockMvc.post("/customers") {
            contentType = APPLICATION_JSON
            content = """{ "name": "$name" }"""
        }.andExpect {
            status { isCreated() }
            jsonPath("$.name") { value(name) }
        }
    }
}
