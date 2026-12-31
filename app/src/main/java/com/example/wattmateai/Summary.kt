package com.example.wattmateai

import java.time.*
import kotlin.math.*

fun List<Entry>.month(m:YearMonth)=filter{it.date.startsWith(m.toString())}
fun List<Entry>.actual():List<Entry> = filter{it.kind=="Usage"||it.kind=="Bill"}
    .groupBy{it.meter to it.date.take(7)}.values.flatMap{group->
        group.filter{it.kind=="Bill"}.ifEmpty{group}
    }
fun List<Entry>.units()=sumOf{it.units}
fun List<Entry>.amount(site:Site)=if(isEmpty())0.0 else
    filter{it.kind=="Bill"}.sumOf{it.cost}+filter{it.kind=="Usage"}.groupBy{it.meter}.values.sumOf{site.price(it.units())}
fun level(value:Double,target:Double)=when{
    value>=target*1.25->"Critical"
    value>target->"High"
    else->"Normal"
}
fun health(units:Double,target:Double,cost:Double,budget:Double)=
    (100-50*(units/target-0.8).coerceIn(0.0,1.0)-50*(cost/budget-0.8).coerceIn(0.0,1.0)).roundToInt()

class Summary(val s:Site,val rows:List<Entry>,val today:LocalDate=LocalDate.now()){
    val m=YearMonth.from(today)
    val days=m.lengthOfMonth()
    val left=days-today.dayOfMonth
    val data=rows.actual()
    val now=data.month(m)
    val previous=data.month(m.minusMonths(1))
    val total=now.units()
    val cost=now.amount(s)
    val baseline=previous.units()
    val expected=if(now.any{it.kind=="Bill"})baseline else baseline*today.dayOfMonth/days
    val change=total-expected
    val status=level(total,s.target)
    val score=health(total,s.target,cost,s.budget)
    val reason=when{
        now.isEmpty()->"Add a reading or bill to begin."
        previous.isEmpty()->"Add last month’s bill to compare."
        else->(if(change>=0)"Up " else "Down ")+abs(change).fmt()+" kWh versus last month’s pace. Largest record: "+now.maxBy{it.units}.label+". Check operating hours and reading coverage."
    }
}
