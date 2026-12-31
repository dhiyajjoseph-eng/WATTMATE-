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

import kotlin.math.abs

data class Projection(val kwh:Double,val spread:Double,val seasonal:Boolean){
    val low get()=(kwh-spread).coerceAtLeast(0.0)
    val high get()=kwh+spread
}
fun project(values:List<Double>,pace:Double?,priorYear:Double?):Projection?{
    val recent=values.take(3)
    if(recent.isEmpty()&&pace==null)return null
    val mean=if(recent.isEmpty())pace!! else recent.average()
    val trend=if(recent.size>1)(recent.first()-recent.last())/(recent.size-1) else 0.0
    var estimate=(mean+trend).coerceAtLeast(0.0)
    if(pace!=null)estimate=(estimate+pace)/2
    if(priorYear!=null)estimate=0.75*estimate+0.25*priorYear
    val error=if(recent.isEmpty())0.0 else recent.map{abs(it-mean)}.average()
    return Projection(estimate,maxOf(error,estimate*if(recent.size<3)0.25 else 0.10),priorYear!=null)
}
fun Summary.forecast(next:Boolean=false):Projection?{
    val month=if(next)m.plusMonths(1) else m
    val history=data.filter{it.date.take(7)<m.toString()}.groupBy{it.date.take(7)}.toSortedMap(reverseOrder())
    val seasonal=history[month.minusYears(1).toString()]?.units()
    return project(history.values.map{it.units()},if(now.isEmpty())null else pace(),seasonal)
}
@Composable fun Prediction(vm:WattModel,a:Summary){
    Heading("Bill prediction","Statistical estimate • calendar months")
    val next=choices(listOf("This month","Next month"))=="Next month"
    val p=a.forecast(next)
    val month=if(next)a.m.plusMonths(1) else a.m
    val s=a.s
    if(p==null)Text("Add at least one reading or historical bill.") else{
        val price=s.price(p.kwh)
        Hero("Predicted "+month,price.cash(),p.kwh.fmt()+" kWh • "+s.price(p.low).cash()+" to "+s.price(p.high).cash())
        Tile("Predicted units",p.low.fmt()+" – "+p.high.fmt()+" kWh",if(price>s.budget)"Over budget" else "Within budget")
        Tile("How it works","Mean of up to 3 recorded months plus endpoint trend, averaged with current pace when available. "+
            (if(p.seasonal)"Same month last year weighs 25%. " else "No seasonal adjustment. ")+
            "Range uses mean absolute deviation, at least 10% (25% with fewer than 3 months). Indicative only. Missing entries can bias results.")
        Action("Save prediction",a.rows.none{it.kind=="Forecast"&&it.date.startsWith(month.toString())}){
            vm.save(Entry(site=s.id,kind="Forecast",date=month.atDay(1).toString(),label=a.today.toString(),units=p.kwh,cost=price))
        }
    }
    Heading("Prediction history")
    a.rows.filter{it.kind=="Forecast"}.forEach{f->
        val bills=a.rows.month(YearMonth.parse(f.date.take(7))).filter{it.kind=="Bill"}
        Tile(f.date.take(7)+" • "+f.cost.cash(),if(bills.isEmpty())"Awaiting bill" else
            "Actual "+bills.amount(s).cash()+" • absolute error "+abs(f.cost-bills.amount(s)).cash())
    }
}