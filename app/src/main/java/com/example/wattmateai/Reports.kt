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
import android.graphics.pdf.PdfDocument
import android.graphics.Paint
import java.io.OutputStream

const val FACTOR=0.710
fun emissions(kwh:Double)=kwh*FACTOR
fun Summary.warnings()=listOfNotNull(
    spikeText(),
    if(total>s.target)"Usage limit exceeded: "+s.target.fmt()+" kWh" else null,
    if(cost>s.spend)"Spending exceeded "+s.spend.cash() else null,
    forecast()?.let{if(s.price(it.kwh)>s.budget)"Predicted charges exceed "+s.budget.cash() else null}
)
@Composable fun AlertRecorder(vm:WattModel,a:Summary){
    val alerts=a.warnings()
    LaunchedEffect(a.s.id,alerts,a.rows.size){
        val missing=alerts.filter{msg->a.rows.none{it.kind=="Alert"&&it.date==a.today.toString()&&it.label==msg}}
        if(missing.isNotEmpty())vm.dao.add(*missing.map{Entry(site=a.s.id,kind="Alert",date=a.today.toString(),label=it)}.toTypedArray())
    }
}
@Composable fun Alerts(vm:WattModel,a:Summary,go:(String)->Unit){
    Heading("Notifications","In-app checks when you open this property")
    val scope=rememberCoroutineScope()
    val history=a.rows.filter{it.kind=="Alert"}
    Action("Edit thresholds"){go("Budget")}
    if(history.isEmpty())Text("No alerts recorded.")
    history.forEach{item->Tile(item.date,item.label,if(item.seen)"Read" else "Mark read",
        if(item.seen)null else ({scope.launch{vm.dao.mark(item.copy(seen=true))};Unit}))}
}
fun exportReport(output:OutputStream,lines:List<String>){
    val doc=PdfDocument()
    try {
        val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        paint.textSize=14f
        val wrapped=lines.flatMap{line->
            val result=mutableListOf<String>()
            var rest=line
            while(rest.isNotEmpty()){
                val count=paint.breakText(rest,true,497f,null).coerceAtLeast(1)
                result+=rest.take(count)
                rest=rest.drop(count)
            }
            result
        }
        wrapped.chunked(26).forEachIndexed{i,part->
            val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,i+1).create())
            paint.color=0xff103b35.toInt()
            page.canvas.drawRect(0f,0f,595f,86f,paint)
            paint.color=android.graphics.Color.WHITE
            paint.textSize=23f
            page.canvas.drawText("WattMate AI    /    Energy report",40f,54f,paint)
            paint.color=0xff071b24.toInt()
            paint.textSize=14f
            part.forEachIndexed{j,line->page.canvas.drawText(line,40f,125f+26*j,paint)}
            doc.finishPage(page)
        }
        doc.writeTo(output)
    } finally {doc.close()}
}
@Composable fun Reports(a:Summary){
    Heading("Monthly report",a.s.title)
    val months=(listOf(a.m.toString())+a.data.map{it.date.take(7)}+a.m.minusMonths(1).toString()).distinct()
    val m=YearMonth.parse(choices(months))
    Text("Compare with")
    val other=YearMonth.parse(choices(months.filter{it!=m.toString()}))
    val current=a.data.month(m)
    val prior=a.data.month(other)
    val total=current.units()
    val s=a.s
    val scope=rememberCoroutineScope()
    val context=LocalContext.current
    val lines=listOf(
        (if(s.sample)"SAMPLE DATA • " else "")+s.title+" • "+(if(s.business)"Business" else "Residential")+" • "+m,
        "Actual recorded consumption: "+total.fmt()+" kWh",
        (if(current.all{it.kind=="Bill"})"Actual" else "Estimated")+" charges: "+current.amount(s).cash(),
        if(prior.isEmpty())"No records for $other" else "$other: "+prior.units().fmt()+" kWh • "+prior.amount(s).cash()+
            " • Change "+(total-prior.units()).fmt()+" kWh",
        "Estimated carbon: "+emissions(total).fmt()+" kg CO₂",
        "India grid 0.710 kg CO₂/kWh • CEA v21 FY 2024–25, NITI Aayog Power Annex E",
        if(m<a.m&&current.any{it.kind=="Bill"}&&total<=s.target&&current.amount(s)<=s.budget)
            "Achievement: within both current targets" else "Targets: "+s.target.fmt()+" kWh • "+s.budget.cash(),
        "Potential savings at 10% lower consumption: "+(total*0.1*s.rate).cash(),
        "Monthly totals reflect recorded meters only."
    )
    var status by remember{mutableStateOf("")}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){uri->
        if(uri!=null)scope.launch{
            status=withContext(Dispatchers.IO){
                runCatching{context.contentResolver.openOutputStream(uri)!!.use{exportReport(it,lines)}}.fold({"PDF saved"},{"Could not save PDF."})
            }
        }
    }
    if(current.isEmpty())Text("No entries for $m.") else{
        Hero("Actual • "+m,total.fmt()+" kWh",lines[2])
        lines.drop(3).forEach{Tile(it)}
        Action("Export PDF"){export.launch("WattMate-$m.pdf")}
        Text(status)
    }
}