package com.example.wattmateai
import org.junit.Test
import org.junit.Assert.*
class SummaryTest { @Test fun checkValues(){
assertEquals(100,health(0.0,100.0,0.0,200.0))
assertEquals("Critical",level(125.0,100.0))
val b=Entry(site=1,kind="Bill",date="2026-11-11",label="B",units=25.0)
assertEquals(25.0,listOf(b,b.copy(kind="Usage")).actual().units(),0.01)
}}
