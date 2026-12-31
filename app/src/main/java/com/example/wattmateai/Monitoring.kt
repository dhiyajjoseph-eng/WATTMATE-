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

fun energy(w:Double,h:Double,standby:Double)=(w*h+standby*(24-h))/1000
@Composable fun Equipment(vm:WattModel,a:Summary,go:(String)->Unit){
    Heading(if(a.s.business)"Equipment" else "Appliances","Estimated from daily schedules • highest usage first")
    val list=a.rows.filter{it.kind=="Device"}.sortedByDescending{it.units}
    val rate=a.s.rate
    Hero("Estimated per month",(list.sumOf{it.units}*a.days).fmt()+" kWh",(list.sumOf{it.units}*rate*a.days).cash()+" excluding fixed charges")
    list.forEachIndexed{i,d->
        val h=d.cost
        val standby=d.meter.toDouble()
        val w=d.note.toDouble()
        Tile("${i+1}. "+d.label,
            "${h.fmt()} h/day • "+(d.units*rate*a.days).cash()+"/month\nStandby "+(standby*(24-h)/1000).fmt()+" kWh/day\n"+
            "A 20% more efficient replacement could save "+(w*h*0.2/1000*a.days*rate).cash()+"/month. "+
            if(h>8)"Review long operating hours." else "Switch off during idle periods.",
            d.units.fmt()+" kWh/day")
    }
    if(list.isNotEmpty())Action("Compare schedules"){go("What-if")}
    Heading("Add appliance")
    val type=choices(if(a.s.business)listOf("Office","Cooling","Machines","Lighting","Other") else listOf("Cooling","Kitchen","Lights","Other"))
    val name=field("Name")
    val w=field("Rated watts").toDoubleOrNull()
    val h=field("Daily operating hours").toDoubleOrNull()
    val standby=field("Standby watts","0").toDoubleOrNull()
    val label="$type • $name"
    Action("Save equipment",name.isNotBlank()&&list.none{it.label==label}&&h!=null&&h in 0.0..24.0&&w!=null&&w in 0.01..1e8&&standby!=null&&standby in 0.0..w){
        vm.save(Entry(site=a.s.id,kind="Device",date=a.today.toString(),label=label,units=energy(w!!,h!!,standby!!),cost=h,meter=standby.toString(),note=w.toString()))
    }
}
fun Summary.daily()=rows.filter{it.kind=="Usage"}.groupBy{it.date}.mapValues{it.value.units()}
@Composable fun Monitoring(a:Summary,sites:List<Site>,all:List<Entry>,go:(String)->Unit){
    Heading("Monitoring","Periodic entries • actual usage")
    val days=a.daily()
    val last=days.keys.maxOrNull()
    val peak=days.maxByOrNull{it.value}
    Hero("Latest daily total",last?.let{days.getValue(it).fmt()+" kWh"}?:"—",last?:"Record usage by period")
    Tile("Monthly target",a.total.fmt()+" / "+a.s.target.fmt()+" kWh",a.status)
    Tile("Highest recorded day",peak?.key?:"No daily data",peak?.value?.fmt().orEmpty())
    val m=YearMonth.parse(choices((0L..11L).map{a.m.minusMonths(it).toString()}))
    Text("Daily kWh • Monday to Sunday")
    val shift=m.atDay(1).dayOfWeek.value-1
    for(week in 0..(shift+m.lengthOfMonth()-1)/7){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(2.dp)){
            for(j in 1..7){
                val n=week*7+j-shift
                val date=if(n in 1..m.lengthOfMonth())m.atDay(n).toString() else ""
                val v=days[date]
                Text(if(date=="")"" else "$n\n"+(v?.fmt()?:"–"),fontSize=11.sp,
                    modifier=Modifier.weight(1f).background(if(v==null)Soft else Mint).padding(3.dp))
            }
        }
    }
    val byPeriod=a.rows.month(m).filter{it.kind=="Usage"}.groupBy{it.label}
    byPeriod.entries.sortedByDescending{it.value.units()}.forEach{(t,list)->
        Tile(t,"${list.size} records",list.units().fmt()+" kWh")
    }
    Text("Locations • "+m)
    sites.forEach{s->Tile(s.title,if(s.sample)"Sample" else "Actual",all.filter{it.site==s.id}.month(m).actual().units().fmt()+" kWh")}
    Action("Usage patterns"){go("Analytics")}
    Action("Add reading"){go("Usage")}
}