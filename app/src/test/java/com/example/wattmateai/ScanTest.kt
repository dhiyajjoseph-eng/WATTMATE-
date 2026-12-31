package com.example.wattmateai
import org.junit.Test
import org.junit.Assert.*
class ScanTest { @Test fun checkValues(){
val f=extract("Units consumed: 235\nAmount due: 1,730.50")
assertEquals("235",f.units)
assertEquals("1730.50",f.cost)
assertTrue(mismatch(100.0,200.0,34.0))
}}
