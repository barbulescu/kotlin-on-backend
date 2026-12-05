package com.example.customer

import org.springframework.stereotype.Component
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.io.InputStream

@Service
class CustomerService(private val repository: CustomerRepository) {

    @Transactional
    fun create(customer: NewCustomer): CustomerDto =
        repository.save(Customer(name = customer.name, email = customer.email)).toDto()
}

/** Reads `name,email` lines after a header line; email may be empty. */
@Component
class CustomerCsv {

    fun read(input: InputStream): List<NewCustomer> =
        input.bufferedReader().lineSequence()
            .drop(1)
            .filter { it.isNotBlank() }
            .map { line ->
                val columns = line.split(",", limit = 2)
                NewCustomer(name = columns[0].trim(), email = columns.getOrNull(1)?.trim()?.ifEmpty { null })
            }
            .toList()
}
