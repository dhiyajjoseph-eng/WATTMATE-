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

fun deviation(current:Double,base:Double)=if(base>0)(current/base-1)*100 else null
fun Summary.spikeText():String?{
    val d=daily().toSortedMap().entries.toList()
    if(d.size<4)return null
    val avg=d.dropLast(1).takeLast(7).map{it.value}.average()
    val change=deviation(d.last().value,avg)?:return null
    if(change<s.spike)return null
    return d.last().key+": "+d.last().value.fmt()+" kWh vs "+avg.fmt()+" kWh average of preceding records (up "+change.fmt()+"%, limit "+s.spike.fmt()+"%). Check extended hours or cooling."
}
fun Summary.pace()=if(now.any{it.kind=="Bill"})total else total/today.dayOfMonth*days
fun Summary.habit():String {
    val records=rows.filter{it.kind=="Usage"}
    val peak=records.groupBy{it.label}.filterValues{it.size>=2}.maxByOrNull{it.value.units()/it.value.size}
        ?:return "Record the same time period on at least two days."
    return peak.key+" has the highest recurring average: "+(peak.value.units()/peak.value.size).fmt()+" kWh over "+peak.value.size+" records."
}
@Composable fun Analytics(a:Summary){
    Heading("Usage patterns",a.s.title)
    Hero("Recorded behaviour",a.status,a.habit())
    Tile("Spike check",a.spikeText()?:"Needs four recorded days and a positive baseline. No spike detected yet.")
    Tile("Usage pace",if(a.pace()>a.s.target)"At this pace, you could exceed the target." else "Below your target at the current pace.",a.pace().fmt()+" kWh")
    val diff=a.cost-a.previous.amount(a.s)
    Tile("Bill change",if(a.previous.isEmpty()||a.now.isEmpty())"Need two months." else
        (if(diff>0)"Higher by "+diff.cash()+". Check tariff changes or longer hours." else "No increase so far.")+" "+a.reason)
    val night=a.rows.month(a.m).filter{it.kind=="Usage"&&it.label=="Night"}.units()
    Tile("Possible waste",if(night>0)"Night use: "+night.fmt()+" kWh. Check idle equipment and timers." else "Check standby loads before closing or bedtime.")
    val ref=a.data.groupBy{it.date.take(7)}.filterKeys{it<a.m.toString()}.values.take(3)
    Tile("Own historical benchmark",if(ref.isEmpty())"No prior months." else
        "Mean of last ${ref.size} recorded months: "+ref.map{it.units()}.average().fmt()+" kWh. No verified peer dataset.")
}