package com.example.customer

import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.net.URI

@RestController
class CustomerController(
    private val repository: CustomerRepository,
    private val customers: CustomerService,
    private val csv: CustomerCsv,
) {

    // Slide "Null safety meets Spring", third version
    @GetMapping("/customers/{id}")
    fun find(@PathVariable id: Long): ResponseEntity<CustomerDto> =
        repository.findByIdOrNull(id)
            ?.let { ResponseEntity.ok(it.toDto()) }
            ?: ResponseEntity.notFound().build()

    // Slide "Null safety meets Spring": String? makes the parameter optional, no required = false
    @GetMapping("/customers")
    fun search(@RequestParam email: String?): List<CustomerDto> =
        if (email == null) repository.findAll().map { it.toDto() }
        else listOfNotNull(repository.findByEmail(email)?.toDto())

    @PostMapping("/customers")
    fun create(@RequestBody customer: NewCustomer): ResponseEntity<CustomerDto> {
        val created = customers.create(customer)
        return ResponseEntity.created(URI("/customers/${created.id}")).body(created)
    }

    // Slide "Checked exceptions vs lambdas"
    @PostMapping("/customers/import")
    fun importCsv(
        @RequestParam files: List<MultipartFile>,
    ): List<CustomerDto> = files
        .flatMap { it.inputStream.use(csv::read) }
        .map(customers::create)
}
