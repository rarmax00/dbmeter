package com.example.dbmeter

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform