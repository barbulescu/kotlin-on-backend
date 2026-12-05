package com.example

import com.example.customer.CustomerRepository
import com.example.customer.NewCustomer
import com.example.customer.CustomerService
import com.example.customer.toDto
import com.example.payment.FakePayments
import com.example.payment.StripePayments
import org.springframework.beans.factory.BeanRegistrarDsl
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import org.springframework.data.repository.findByIdOrNull
import org.springframework.web.servlet.function.ServerRequest
import org.springframework.web.servlet.function.ServerResponse
import org.springframework.web.servlet.function.body
import org.springframework.web.servlet.function.router
import java.net.URI

// Slide "More DSLs: routes, beans, tests"
class AppBeans : BeanRegistrarDsl({
    registerBean<CustomerHandler>()
    profile("dev") {
        registerBean { FakePayments() }
    }
    profile("!dev") {
        registerBean { StripePayments(bean()) }
    }
})

@Configuration
@Import(AppBeans::class)
class AppConfig {

    // Functional endpoints in Spring MVC, next to the annotated /customers controller
    @Bean
    fun routes(handler: CustomerHandler) = router {
        "/functional/customers".nest {
            GET("/{id}", handler::find)
            POST(handler::create)
        }
    }
}

class CustomerHandler(
    private val repository: CustomerRepository,
    private val customers: CustomerService,
) {

    fun find(request: ServerRequest): ServerResponse =
        repository.findByIdOrNull(request.pathVariable("id").toLong())
            ?.let { ServerResponse.ok().body(it.toDto()) }
            ?: ServerResponse.notFound().build()

    fun create(request: ServerRequest): ServerResponse {
        val created = customers.create(request.body<NewCustomer>())
        return ServerResponse.created(URI("/functional/customers/${created.id}")).body(created)
    }
}
