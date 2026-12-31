package com.example.wattmateai
import org.junit.Test
import org.junit.Assert.assertEquals
class TariffTest {
 @Test fun fixedOnce(){
    val s=Site(owner="a",title="Home",business=false,details="",rate=7.0,fixed=30.0)
    assertEquals(100.0,s.price(10.0),0.001)
 }
}