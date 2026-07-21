package com.objectknowledgebase.backend

import io.github.cdimascio.dotenv.Dotenv
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class BackendApplication

fun main(args: Array<String>) {
	// Load .env file and set System properties
	val dotenv = Dotenv.configure()
		.directory("${System.getProperty("user.dir")}")
		.load()
	
	dotenv.entries().forEach { entry ->
		System.setProperty(entry.key, entry.value)
	}
	
	runApplication<BackendApplication>(*args)
}
