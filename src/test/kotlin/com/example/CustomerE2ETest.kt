package com.example

import com.example.customer.Customer
import com.example.customer.CustomerDto
import com.example.customer.CustomerRepository
import com.example.customer.NewCustomer
import com.example.overview.NewOrder
import com.example.overview.OrderDto
import com.example.overview.Overview
import org.junit.jupiter.api.Test
import org.springframework.core.io.ByteArrayResource
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.http.MediaType.MULTIPART_FORM_DATA
import org.springframework.http.client.MultipartBodyBuilder
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.web.servlet.client.RestTestClient
import org.springframework.test.web.servlet.client.expectBody
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail

// Slide "Tests: low risk, high learning": nothing mocked, so it survives the Java → Kotlin conversion
@E2ETest
class CustomerE2ETest(
    val client: RestTestClient,
    val customers: CustomerRepository,
    val jdbc: JdbcClient,
) {

    @Test
    fun `finds a stored customer`() {
        val adaId = assertNotNull(customers.save(aCustomer()).id)

        val found = client.getOk<CustomerDto>("/customers/{id}", adaId)

        assertEquals("Ada", found.name)
    }

    @Test
    fun `returns 404 when customer does not exist`() {
        client.get().uri("/customers/{id}", Long.MAX_VALUE)
            .exchange()
            .expectStatus().isNotFound()
    }

    @Test
    fun `email is an optional filter`() {
        val grace = customers.save(aCustomer(name = "Grace", email = "grace.search@example.com"))

        val byEmail = client.getOk<List<CustomerDto>>("/customers?email={email}", "grace.search@example.com")
        val unknown = client.getOk<List<CustomerDto>>("/customers?email={email}", "nobody@example.com")
        val all = client.getOk<List<CustomerDto>>("/customers")

        assertEquals(listOf(grace.id), byEmail.map { it.id })
        assertEquals(emptyList(), unknown)
        assertTrue(all.any { it.id == grace.id })
    }

    @Test
    fun `created customer is stored in PostgreSQL and found by id`() {
        val created = client.postCreated<CustomerDto>("/customers", NewCustomer("Ada", "ada@example.com"))

        val row = jdbc.sql("select name, email from customer where id = ?")
            .param(created.id)
            .query { rs, _ -> rs.getString("name") to rs.getString("email") }
            .single()
        assertEquals("Ada" to "ada@example.com", row)

        assertEquals(created, client.getOk<CustomerDto>("/customers/{id}", created.id))
    }

    @Test
    fun `csv import stores every row`() {
        val csv = "name,email\nGrace,grace@example.com\nLinus,\n"
        val form = MultipartBodyBuilder().apply {
            part("files", object : ByteArrayResource(csv.toByteArray()) {
                override fun getFilename() = "customers.csv"
            })
        }.build()

        val imported = client.post().uri("/customers/import")
            .contentType(MULTIPART_FORM_DATA)
            .body(form)
            .exchange()
            .expectStatus().isOk()
            .expectBody<List<CustomerDto>>()
            .returnResult().responseBody ?: fail("Empty response body")

        assertEquals(listOf("Grace" to "grace@example.com", "Linus" to null), imported.map { it.name to it.email })
        val stored = jdbc.sql("select count(*) from customer where id in (:ids)")
            .param("ids", imported.map { it.id })
            .query(Long::class.java)
            .single()
        assertEquals(2L, stored)
    }

    @Test
    fun `overview combines the customer and recent orders`() {
        val customer = client.postCreated<CustomerDto>("/customers", NewCustomer("Ada"))
        client.postCreated<OrderDto>("/customers/{id}/orders", NewOrder("Keyboard", BigDecimal("49.90")), customer.id)

        val overview = client.getOk<Overview>("/customers/{id}/overview", customer.id)

        assertEquals(customer, overview.customer)
        assertEquals(listOf(OrderDto("Keyboard", BigDecimal("49.90"))), overview.recentOrders)
    }

    @Test
    fun `functional route reads from the same table`() {
        val created = client.postCreated<CustomerDto>("/functional/customers", NewCustomer("Barbara"))

        assertEquals(created, client.getOk<CustomerDto>("/customers/{id}", created.id))
    }
}

private fun aCustomer(name: String = "Ada", email: String? = null) = Customer(name, email)

private inline fun <reified T : Any> RestTestClient.getOk(uri: String, vararg uriVariables: Any): T =
    get().uri(uri, *uriVariables)
        .exchange()
        .expectStatus().isOk()
        .expectBody<T>()
        .returnResult().responseBody ?: fail("Empty response body")

private inline fun <reified T : Any> RestTestClient.postCreated(uri: String, body: Any, vararg uriVariables: Any): T =
    post().uri(uri, *uriVariables)
        .contentType(APPLICATION_JSON)
        .body(body)
        .exchange()
        .expectStatus().isCreated()
        .expectBody<T>()
        .returnResult().responseBody ?: fail("Empty response body")
