package com.example.overview

import com.example.customer.CustomerDto
import com.example.customer.CustomerRepository
import com.example.customer.toDto
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType.IDENTITY
import jakarta.persistence.Id
import jakarta.persistence.Table
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus.CREATED
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.time.Instant

@Entity
@Table(name = "orders")
class Order(
    var customerId: Long,
    var item: String,
    var amount: BigDecimal,
    var createdAt: Instant = Instant.now(),
    @Id @GeneratedValue(strategy = IDENTITY)
    var id: Long? = null,
)

interface OrderRepository : JpaRepository<Order, Long> {
    fun findTop5ByCustomerIdOrderByCreatedAtDesc(customerId: Long): List<Order>
}

data class OrderDto(val item: String, val amount: BigDecimal)

data class NewOrder(val item: String, val amount: BigDecimal)

data class Overview(val customer: CustomerDto, val recentOrders: List<OrderDto>)

private fun Order.toDto() = OrderDto(item = item, amount = amount)

@RestController
class OverviewController(
    private val customers: CustomerRepository,
    private val orders: OrderRepository,
) {

    // Slide "Coroutines: async that reads like sync". JDBC blocks, so both calls run on Dispatchers.IO;
    // without it they would run one after the other.
    @GetMapping("/customers/{id}/overview")
    suspend fun overview(@PathVariable id: Long): ResponseEntity<Overview> = coroutineScope {
        val customer = async(Dispatchers.IO) { customers.findByIdOrNull(id) }
        val recentOrders = async(Dispatchers.IO) { orders.findTop5ByCustomerIdOrderByCreatedAtDesc(id) }
        customer.await()
            ?.let { ResponseEntity.ok(Overview(it.toDto(), recentOrders.await().map { order -> order.toDto() })) }
            ?: ResponseEntity.notFound().build()
    }

    @PostMapping("/customers/{id}/orders")
    fun addOrder(@PathVariable id: Long, @RequestBody order: NewOrder): ResponseEntity<OrderDto> {
        if (!customers.existsById(id)) return ResponseEntity.notFound().build()
        val saved = orders.save(Order(customerId = id, item = order.item, amount = order.amount))
        return ResponseEntity.status(CREATED).body(saved.toDto())
    }
}
