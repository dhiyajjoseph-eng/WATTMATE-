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

fun saving(w:Double,idle:Double,h:Double,alternative:Double,days:Int)=
    (energy(w,h,idle)-energy(w,alternative,idle))*days

@Composable fun Budget(vm:WattModel,a:Summary){
    val s=a.s
    Heading("Budget planner",s.title)
    val scope=rememberCoroutineScope()
    val price=field("Rate per kWh ₹",s.rate.toString()).toDoubleOrNull()
    val fixed=field("Fixed monthly charge ₹",s.fixed.toString()).toDoubleOrNull()
    val budget=field("Budget ₹",s.budget.toString()).toDoubleOrNull()
    val target=field("Monthly kWh limit",s.target.toString()).toDoubleOrNull()
    val spike=field("Daily spike alert %",s.spike.toString()).toDoubleOrNull()
    val spend=field("Spending alert ₹",s.spend.toString()).toDoubleOrNull()
    var saved by remember{mutableStateOf(false)}
    Action("Save limits and tariff",listOf(price,budget,target,spike,spend).all{it!=null&&it in 0.001..1e10}&&fixed!=null&&fixed in 0.0..1e10){
        scope.launch {
            vm.dao.edit(s.copy(rate=price!!,fixed=fixed!!,budget=budget!!,target=target!!,spike=spike!!,spend=spend!!))
            saved=true
        }
    }
    if(saved)Text("Saved for "+s.title)
    a.forecast()?.let{p->
        val balance=s.budget-s.price(p.kwh)
        Tile("Predicted balance",if(balance<0)"Over budget" else "Under budget",balance.cash())
    }
    Text("Estimates use the saved flat rate and fixed charge. Adjust to match your provider.")
}
@Composable fun Simulator(a:Summary,go:(String)->Unit){
    Heading("What-if simulator",if(a.s.business)"Compare business operating hours" else "Compare daily schedules")
    val devices=a.rows.filter{it.kind=="Device"}
    if(devices.isEmpty()){
        Action("Add an appliance"){go("Appliances")}
        return
    }
    val selected=choices(devices.map{it.label})
    val d=devices.first{it.label==selected}
    val rate=a.s.rate
    val w=d.note.toDouble()
    val idle=d.meter.toDouble()
    val alt=field("Alternative hours per day",(d.cost-1).coerceAtLeast(0.0).toString()).toDoubleOrNull()
    val goal=field("Desired monthly reduction ₹","100").toDoubleOrNull()
    if(alt==null||alt !in 0.0..24.0||goal==null||goal !in 0.0..1e10){Text("Enter 0–24 hours and a positive goal.");return}
    val delta=saving(w,idle,d.cost,alt,a.days)
    val perHour=(w-idle)*rate*a.days/1000
    Hero("Estimated savings • "+a.days+" days",(delta*rate).cash(),delta.fmt()+" kWh • negative means additional cost")
    Tile("Current • "+d.cost.fmt()+" h/day","Estimated",(d.units*a.days*rate).cash())
    Tile("Proposed • "+alt.fmt()+" h/day","Estimated",((d.units*a.days-delta)*rate).cash())
    Tile("Target plan",if(perHour<=0||goal>perHour*d.cost)"This equipment alone cannot meet your goal. Try a second device." else
        "Reduce daily use by "+(goal/perHour).fmt()+" hours to save "+goal.cash()+".")
    Action("Compare another appliance"){go("Appliances")}
}