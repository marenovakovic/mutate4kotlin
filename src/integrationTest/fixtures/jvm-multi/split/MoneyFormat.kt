package com.example.core

fun format(money: Money): String = "${money.cents / 100}.${(money.cents % 100).toString().padStart(2, '0')}"
