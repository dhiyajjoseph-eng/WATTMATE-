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

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.room.Room

val Ink=Color(0xFF071B24)
val Pine=Color(0xFF103B35)
val Mint=Color(0xFF8CE8C0)
val Green=Color(0xFF18A875)
val Paper=Color(0xFFF6FAF8)
val Soft=Color(0xFFE5F4ED)
val round=RoundedCornerShape(20.dp)
fun Double.fmt()=String.format(java.util.Locale.US,"%,.2f",this).removeSuffix(".00")
fun Double.cash()="₹"+fmt()
class MainActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme=lightColorScheme(primary=Pine,background=Paper,onBackground=Ink,
                secondaryContainer=Soft,surface=Paper,onSurface=Ink)){
                Workspace(androidx.lifecycle.viewmodel.compose.viewModel())
            }
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class WattModel(app:Application):AndroidViewModel(app){
    val dao=Room.databaseBuilder(app,WattDb::class.java,"watt.db").build().ledger()
    val recovery=MutableStateFlow<Pair<Account,String>?>(null)
    val session=MutableStateFlow<Account?>(null)
    val selected=MutableStateFlow(0L)
    val sites=session.flatMapLatest { dao.sites(it?.email.orEmpty()) }
        .stateIn(viewModelScope,SharingStarted.Eagerly,emptyList())
    val entries=session.flatMapLatest { dao.entries(it?.email.orEmpty()) }
        .stateIn(viewModelScope,SharingStarted.Eagerly,emptyList())
    fun save(vararg items:Entry){ viewModelScope.launch { dao.add(*items) } }
}

@Composable fun Heading(title:String,sub:String=""){
    Text(title,fontSize=30.sp,lineHeight=34.sp,fontWeight=FontWeight.Black,letterSpacing=(-1).sp)
    if(sub.isNotBlank()) Text(sub,color=Pine,fontSize=14.sp)
}
@Composable fun Hero(label:String,value:String,detail:String,plot:List<Double> = emptyList()){
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Ink,Pine)),round).padding(19.dp),
        verticalArrangement=Arrangement.spacedBy(7.dp)){
        Text(label.uppercase(),color=Mint,fontSize=11.sp,fontWeight=FontWeight.Bold)
        Text(value,color=Color.White,fontSize=32.sp,fontWeight=FontWeight.Black,lineHeight=36.sp)
        Text(detail,color=Soft,fontSize=14.sp)
        if(plot.size>1) Canvas(Modifier.fillMaxWidth().height(50.dp)){
            val max=plot.max().coerceAtLeast(1.0)
            fun point(i:Int)=androidx.compose.ui.geometry.Offset(size.width*i/plot.lastIndex,size.height*(1-plot[i]/max).toFloat())
            for(i in 1..plot.lastIndex) drawLine(Mint,point(i-1),point(i),5f)
        }
    }
}
@Composable fun Tile(title:String,body:String="",value:String="",tap:(()->Unit)?=null){
    Row(Modifier.fillMaxWidth().background(if(tap==null) Color.White else Soft,round)
        .border(1.dp,Color(0xFFD2EAE0),round).then(if(tap!=null) Modifier.clickable{tap()} else Modifier)
        .padding(15.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)){
            Text(title,fontWeight=FontWeight.Bold,color=Ink)
            if(body.isNotEmpty()) Text(body,color=Pine,fontSize=13.sp,lineHeight=18.sp)
        }
        if(value.isNotEmpty()) Text(value,fontWeight=FontWeight.Bold,modifier=Modifier.widthIn(max=125.dp))
        if(tap!=null) Text("  ›",color=Pine)
    }
}
@Composable fun Action(title:String,enabled:Boolean=true,click:()->Unit){
    Button(click,Modifier.fillMaxWidth().heightIn(min=50.dp),enabled=enabled,
        colors=ButtonDefaults.buttonColors(containerColor=Green,contentColor=Ink)){
        Text(title,fontWeight=FontWeight.Bold)
    }
}

val tabs=listOf("Home","Monitoring","Appliances","Assistant","More")
@Composable fun Workspace(vm:WattModel){
    val user=vm.session.collectAsStateWithLifecycle().value
    val sites=vm.sites.collectAsStateWithLifecycle().value.filter{it.owner==user?.email}
    val current=vm.selected.collectAsStateWithLifecycle().value
    val site=sites.find{it.id==current}?:sites.firstOrNull()
    val all=vm.entries.collectAsStateWithLifecycle().value.filter{row->sites.any{it.id==row.site}}
    val rows=all.filter{it.site==site?.id}
    if(user==null||site==null){
        Column(Modifier.fillMaxSize().background(Paper).safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)){
            if(user==null) Access(vm) else Setup(vm,user){}
        }
        return
    }
    key(site.id){
        AlertRecorder(vm,Summary(site,rows))
        val nav=rememberNavController()
        val route=nav.currentBackStackEntryAsState().value?.destination?.route?:"Home"
        val icons=listOf(Icons.Default.Home,Icons.Default.DateRange,Icons.Default.List,Icons.Default.Star,Icons.Default.MoreVert)
        fun open(page:String){nav.navigate(page){launchSingleTop=true; if(page in tabs) popUpTo("Home")}}
        val more=listOf("Notifications","Reports","Budget","What-if","Prediction","Analytics","Bill","Usage","Meters","History","Properties","Add property")
        Scaffold(bottomBar={
            NavigationBar(containerColor=Color.White){
                tabs.forEachIndexed{i,t->NavigationBarItem(route==t,{open(t)},
                    icon={Icon(icons[i],null)},label={Text(t,fontSize=10.sp,maxLines=1)})}
            }
        }){pad->
            NavHost(nav,"Home",Modifier.padding(pad).imePadding()){
                (tabs+more).forEach { page->composable(page){
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement=Arrangement.spacedBy(12.dp)){
                        Text("ϟ   WATTMATE AI   /   "+(if(site.business)"BUSINESS" else "HOME")+" WORKSPACE",
                            fontSize=12.sp,fontWeight=FontWeight.Black,color=Pine,modifier=Modifier.clickable{open("Properties")})
                        if(site.sample) Text("SAMPLE DATA • Demo property",color=Pine,fontWeight=FontWeight.Bold)
                        if(page !in tabs) TextButton({nav.popBackStack()}){Text("‹ Back")}
                        val a=Summary(site,rows)
                        when(page){
                            "Notifications"->Alerts(vm,a,::open)
                            "Reports"->Reports(a)
                            "Assistant"->Assistant(a,::open)
                            "Budget"->Budget(vm,a)
                            "What-if"->Simulator(a,::open)
                            "Prediction"->Prediction(vm,a)
                            "Analytics"->Analytics(a)
                            "Monitoring"->Monitoring(a,sites,all,::open)
                            "Appliances"->Equipment(vm,a,::open)
                            "Bill","Usage","Meters","History"->Bills(vm,a,page)
                            "Home"->Dashboard(a,::open)
                            "Add property"->Setup(vm,user){open("Home")}
                            "Properties"->{
                                Heading("Switch property",user.name+" • "+user.email)
                                sites.forEach{s->Tile(s.title,s.details,if(s.sample)"Demo" else ""){vm.selected.value=s.id;open("Home")}}
                                Action("Add property"){open("Add property")}
                            }
                            "More"->{
                                Heading("More",site.title)
                                more.forEach{ Tile(it,tap={open(it)}) }
                                Action("Sign out"){vm.session.value=null;vm.selected.value=0}
                            }
                            else->{
                                Heading(page,site.title+" • "+site.details)
                                Tile("Meter",rows.filter{it.kind=="Meter"}.joinToString{it.label})
                                Tile("Tariff",site.rate.cash()+" / kWh")
                                Tile("Manage properties",tap={open("Properties")})
                            }
                        }
                    }
                }}
            }
        }
    }
}
