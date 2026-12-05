package com.example.customer

// Slide "Data classes: goodbye Lombok"
data class CustomerDto(
    val id: Long,
    val name: String,
    val email: String? = null,
)

data class NewCustomer(
    val name: String,
    val email: String? = null,
)

// Slide "Extension functions kill duplication"; internal because the controller, service and handler share it
internal fun Customer.toDto() = CustomerDto(id = requireNotNull(id), name = name, email = email)
