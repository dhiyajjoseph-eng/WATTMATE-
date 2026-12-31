package com.example.wattmateai
import org.junit.Test
import org.junit.Assert.*
class AssistantTest { @Test fun checkValues(){
val s=Site(owner="a",title="Home",business=false,details="",rate=7.0)
val a=Summary(s,emptyList())
assertTrue(answer("Why is my bill higher?",a).contains("Add a reading"))
assertTrue(answer("How can I save?",a).contains("bedtime"))
assertTrue(answer("saving",Summary(s.copy(business=true),emptyList())).contains("closing"))
}}
