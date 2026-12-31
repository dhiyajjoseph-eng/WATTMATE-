package com.example.wattmateai
import org.junit.Test
import org.junit.Assert.*
class SavingTest { @Test fun checkValues(){
assertEquals(29.7,saving(1000.0,10.0,4.0,3.0,30),0.001)
assertTrue(saving(900.0,0.0,1.0,2.0,30)<0)
}}
