package com.example

import com.example.customer.CustomerDto
import com.example.customer.NewCustomer
import com.example.overview.NewOrder
import com.example.overview.OrderDto
import com.example.overview.Overview
import org.junit.jupiter.api.Test
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.context.annotation.Import
import org.springframework.core.io.ByteArrayResource
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.http.MediaType.MULTIPART_FORM_DATA
import org.springframework.http.client.MultipartBodyBuilder
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.web.servlet.client.RestTestClient
import org.springframework.test.web.servlet.client.expectBody
import java.math.BigDecimal
import kotlin.test.assertEquals

// Slide "…and back in the tests"
private inline fun <reified T : Any> RestTestClient.getOk(
    uri: String, vararg uriVariables: Any,
): T =
    get().uri(uri, *uriVariables)
        .exchange()
        .expectStatus().isOk()
        .expectBody<T>()
        .returnResult().responseBody!!

private inline fun <reified T : Any> RestTestClient.postCreated(uri: String, body: Any, vararg uriVariables: Any): T =
    post().uri(uri, *uriVariables)
        .contentType(APPLICATION_JSON)
        .body(body)
        .exchange()
        .expectStatus().isCreated()
        .expectBody<T>()
        .returnResult().responseBody!!

/** End to end: HTTP on a random port → controller → JPA → PostgreSQL in a container. */
@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration::class)
class CustomerE2ETest(
    val client: RestTestClient,
    val jdbc: JdbcClient,
) {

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
    fun `unknown customer returns 404`() {
        client.get().uri("/customers/{id}", Long.MAX_VALUE)
            .exchange()
            .expectStatus().isNotFound()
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
            .returnResult().responseBody!!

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
