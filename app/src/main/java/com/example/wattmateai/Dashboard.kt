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

@Composable fun Dashboard(a:Summary,go:(String)->Unit){
    val s=a.s
    Heading(if(s.business)"Your business energy" else "Your energy today",s.title+" • "+a.m+" • "+a.left+" days left")
    a.forecast()?.let{p->
        Tile("Predicted bill",s.price(p.low).cash()+" to "+s.price(p.high).cash(),s.price(p.kwh).cash()){go("Prediction")}
    }
    Hero(if(a.now.isEmpty())"No readings" else if(a.now.all{it.kind=="Bill"})"Actual bill" else "Estimated charges so far",
        if(a.now.isEmpty())"—" else a.cost.cash(),a.total.fmt()+" kWh recorded • "+s.rate.cash()+"/kWh",
        a.now.reversed().map{it.units})
    Tile("Actual usage",a.total.fmt()+" of "+s.target.fmt()+" kWh",a.status){go("Monitoring")}
    Tile("Energy health score","50 points each for usage and cost. Penalties start at 80% of each monthly limit, reaching 50 at 180%.",if(a.now.isEmpty())"—" else "${a.score} / 100")
    Tile("Daily allowance","Budget "+s.budget.cash(),((s.budget-a.cost).coerceAtLeast(0.0)/(a.left+1)).cash()){go("Budget")}
    Tile("What’s driving your bill?",a.reason)
    Tile("Today’s energy insight",if(a.cost>s.budget)"Over budget by "+(a.cost-s.budget).cash() else "Cutting 1 kWh daily could save "+(s.rate*a.left).cash()+" this cycle."){go("Appliances")}
    Tile("Saving plan",a.advice()){go("Assistant")}
    if(a.warnings().isNotEmpty())Tile("Important alerts",a.warnings().first()){go("Notifications")}
    Action("Upload bill"){go("Bill")}
    Action("Add reading"){go("Usage")}
}