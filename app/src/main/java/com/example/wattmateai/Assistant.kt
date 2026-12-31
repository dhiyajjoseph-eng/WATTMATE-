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

fun Summary.advice():String {
    val lead=rows.filter{it.kind=="Device"&&it.cost>0.0}.maxByOrNull{it.units}
    val context=if(s.business)"After closing, review office lighting and cooling timers." else "At bedtime, switch off idle entertainment equipment."
    if(lead==null)return context+" Add appliances for a schedule estimate."
    val reduction=minOf(lead.cost,1.0)
    val saved=saving(lead.note.toDouble(),lead.meter.toDouble(),lead.cost,lead.cost-reduction,days)
    return context+" If safe for "+lead.label+", cut "+reduction.fmt()+" h/day. Estimated monthly change: "+saved.fmt()+" kWh or "+(saved*s.rate).cash()+" at your rate."
}
fun answer(question:String,a:Summary):String{
    val q=question.lowercase()
    fun any(vararg words:String)=words.any{q.contains(it)}
    return when{
        any("why","higher","increase","spike","unusual")->a.reason+" "+(a.spikeText()?:a.habit())+" Compare tariff changes as well."
        any("save","saving","reduce","optim","equipment","appliance","shop","business")->a.advice()
        any("predict","forecast","next","budget")->a.forecast(any("next"))?.let{
            "Predicted "+a.s.price(it.low).cash()+" – "+a.s.price(it.high).cash()+" versus "+a.s.budget.cash()+" budget."
        }?:"Add a bill or a reading first."
        any("last month","previous")->if(a.previous.isEmpty())"No previous month data." else
            a.baseline.fmt()+" kWh • "+a.previous.amount(a.s).cash()+" recorded or estimated."
        any("bill","cost","charge","usage","units","electric","kwh")->if(a.now.isEmpty())"No current readings." else
            a.total.fmt()+" recorded kWh. Charges based on bills and estimates: "+a.cost.cash()+". "+a.reason
        any("pattern","peak","night")->a.habit()
        else->"I can explain bills, usage changes, forecasts, budgets, peak periods and saving options using this property’s records."
    }
}
@Composable fun Assistant(a:Summary,go:(String)->Unit){
    Heading("Energy assistant","Offline • rule-based answers for "+a.s.title)
    val messages=remember{mutableStateListOf<Pair<String,String>>()}
    val question=field("Ask about your energy")
    fun ask(q:String){messages.add(0,q to answer(q,a))}
    Action("Ask WattMate",question.isNotBlank()){ask(question)}
    messages.firstOrNull()?.let{Hero("WattMate AI",it.first,it.second)}
    listOf("Why is my bill higher?","What is next month’s forecast?","How can I save?").forEach{q->Tile(q,tap={ask(q)})}
    Tile("Daily action",a.advice()){go("What-if")}
    Tile("Monthly plan",a.habit()+" Review your usage against "+a.s.target.fmt()+" kWh each week."){go("Analytics")}
    messages.drop(1).forEach{Tile(it.first,it.second)}
}