package com.example.wattmateai
import org.junit.Test
import org.junit.Assert.*
class DeviationTest { @Test fun checkValues(){
assertNull(deviation(23.0,0.0))
assertEquals(25.0,deviation(25.0,20.0)!!,0.01)
}}
