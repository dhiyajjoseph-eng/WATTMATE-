package com.example.wattmateai
import org.junit.Test
import org.junit.Assert.*
class CarbonTest { @Test fun checkValues(){
assertEquals(71.0,emissions(100.0),0.0001)
val s=Site(owner="a",title="Shop",business=true,details="",rate=9.0)
val row=Entry(site=1,kind="Bill",date=java.time.LocalDate.now().toString(),label="Bill",units=400.0,cost=3600.0)
assertTrue(Summary(s,listOf(row)).warnings().size>=2)
}}
