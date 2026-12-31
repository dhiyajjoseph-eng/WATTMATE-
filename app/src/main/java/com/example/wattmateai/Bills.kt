package com.example.wattmateai

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.*

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs

val periods=listOf("Morning","Afternoon","Evening","Night")
@Composable fun choices(values:List<String>):String {
    var choice by remember(values){mutableStateOf(values.firstOrNull().orEmpty())}
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        values.forEach { s->FilterChip(choice==s,{choice=s},{Text(s)}) }
    }
    return choice
}
@Composable fun Bills(vm:WattModel,a:Summary,initial:String){
    val meters=a.rows.filter{it.kind=="Meter"}.map{it.label}
    Heading("Bills & readings",a.s.title)
    val mode=choices((listOf(initial)+listOf("Bill","Usage","History","Meters")).distinct())
    val meter=choices(meters)
    val entries=a.rows.filter{it.meter==meter}
    when(mode){
        "Meters"->{
            val name=field("New meter name").trim()
            Action("Add meter",name.isNotBlank()&&name !in meters){
                vm.save(Entry(site=a.s.id,kind="Meter",date=a.today.toString(),label=name))
            }
        }
        "History"-> entries.forEach{Tile(it.date+" • "+it.label,it.note, it.units.fmt()+" kWh"+if(it.kind=="Bill")" • "+it.cost.cash() else "")}
        else->key(mode,meter){
            var raw by remember{mutableStateOf("")}
            var busy by remember{mutableStateOf(false)}
            var result by remember{mutableStateOf("")}
            val bill=mode=="Bill"
            val context=LocalContext.current
            val scope=rememberCoroutineScope()
            val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
                if(uri!=null)scope.launch{
                    busy=true
                    raw=runCatching{scan(context,uri)}.getOrDefault("")
                    result=if(raw.isBlank())"No text found. Enter details manually." else "Verify the extracted fields and billing date."
                    busy=false
                }
            }
            if(bill)Action(if(busy)"Scanning…" else "Upload image or PDF",!busy){
                pick.launch(arrayOf("image/*","application/pdf"))
            }
            if(result.isNotBlank())Text(result)
            key(raw){
                val f=extract(raw)
                if(raw.isNotBlank())Tile("OCR text",raw.take(700))
                val date=runCatchingDate(field(if(bill)"Bill month date • YYYY-MM-DD" else "Date • YYYY-MM-DD",a.today.toString()))
                val label=if(bill)field("Billing period",f.period) else choices(periods)
                val start=field("Previous reading (optional)",f.start).toDoubleOrNull()
                val end=field("Current reading (optional)",f.end).toDoubleOrNull()
                val delta=if(start!=null&&end!=null)end-start else null
                val units=field("Actual kWh",f.units.ifBlank{delta?.toString().orEmpty()}).toDoubleOrNull()
                val cost=if(bill)field("Actual amount ₹",f.cost).toDoubleOrNull() else 0.0
                val duplicate=entries.any{it.kind==mode&&if(bill)it.date.take(7)==date.toString().take(7) else it.date==date.toString()&&it.label==label}
                if(duplicate)Text("Already recorded for this meter and period.",color=MaterialTheme.colorScheme.error)
                val bad=start!=null&&end!=null&&units!=null&&mismatch(start,end,units)
                if(bad)Text("Meter difference is $delta kWh. Correct the readings or units.")
                Text("One bill per meter per calendar month replaces that month’s manual totals in reports.")
                Action("Verify and save",!busy&&!duplicate&&!bad&&meter.isNotBlank()&&date!=null&&!date.isAfter(a.today)&&
                    units!=null&&units in 0.0..1e9&&cost!=null&&cost in 0.0..1e12&&label.isNotBlank()){
                    vm.save(Entry(site=a.s.id,kind=mode,date=date.toString(),label=label,units=units!!,cost=cost!!,meter=meter,
                        note="Actual • "+(start?.toString()?:"—")+" → "+(end?.toString()?:"—")))
                    result="Saved to history."
                }
            }
        }
    }
}
fun runCatchingDate(value:String)=runCatching{LocalDate.parse(value)}.getOrNull()
