package br.com.sf.json2json.app

import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication

@SpringBootApplication(scanBasePackages = ["br.com.sf.json2json"]) class Application

fun main(args: Array<String>) {
    SpringApplication.run(Application::class.java, *args)
}
