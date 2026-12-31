package com.example.wattmateai
import org.junit.Test
import org.junit.Assert.*
class EnergyTest { @Test fun checkValues(){
assertEquals(2.11,energy(1000.0,2.0,5.0),0.0001)
assertEquals(0.12,energy(0.0,0.0,5.0),0.0001)
}}
