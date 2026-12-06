package com.example.overview

import com.example.customer.CustomerDto
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Slide "Read-only in the type"
class ImmutabilityTest {

    private val keyboard = OrderDto("Keyboard", BigDecimal("49.90"))
    private val mouse = OrderDto("Mouse", BigDecimal("19.90"))
    private val monitor = OrderDto("Monitor", BigDecimal("199.00"))
    private val overview = Overview(CustomerDto(id = 1, name = "Ada"), listOf(keyboard, mouse))

    @Test
    fun `java list compiles add and fails at runtime`() {
        val orders = java.util.List.of(keyboard, mouse)   // platform type: (Mutable)List<OrderDto!>

        assertFailsWith<UnsupportedOperationException> { orders.add(monitor) }
    }

    @Test
    fun `plus returns a new list and copy a new object`() {
        val orders = listOf(keyboard, mouse)
        // orders.add(monitor)   ❌ compile error: List has no add()
        val more = orders + monitor
        val updated = overview.copy(recentOrders = overview.recentOrders + monitor)

        assertEquals(listOf(keyboard, mouse), orders)
        assertEquals(listOf(keyboard, mouse, monitor), more)
        assertEquals(listOf(keyboard, mouse), overview.recentOrders)
        assertEquals(listOf(keyboard, mouse, monitor), updated.recentOrders)
    }

    @Test
    fun `buildList is mutable inside and read-only outside`() {
        val report = buildList {
            add("Orders for ${overview.customer.name}")
            overview.recentOrders.forEach { add("${it.item}: ${it.amount}") }
        }

        assertEquals(listOf("Orders for Ada", "Keyboard: 49.90", "Mouse: 19.90"), report)
    }

    @Test
    fun `read-only is a view, not a frozen copy`() {
        val backing = mutableListOf(keyboard)
        val view = Overview(overview.customer, backing)

        backing.clear()

        assertEquals(emptyList(), view.recentOrders)
    }
}
