package com.example.wattmateai
import org.junit.Test
import org.junit.Assert.*
class AccessTest { @Test fun checkValues(){
val code=randomCode()
val hash=digest(code)
assertTrue(matches(code,hash))
assertFalse(matches(code+"x",hash))
assertNotEquals(randomCode(),code)
}}
