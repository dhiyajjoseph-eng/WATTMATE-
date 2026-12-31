package com.example.wattmateai
import org.junit.Test
import org.junit.Assert.*
class ForecastTest { @Test fun checkValues(){
assertNull(project(emptyList(),null,null))
val p=project(listOf(120.0,110.0,100.0),null,160.0)!!
assertEquals(130.0,p.kwh,0.001)
assertTrue(p.low<p.kwh&&p.high>p.kwh)
}}
