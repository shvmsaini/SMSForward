package io.github.shvmsaini.smsforward

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class SmsForwardApplication

fun main(args: Array<String>) {
    runApplication<SmsForwardApplication>(*args)
}
