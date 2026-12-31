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

import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import java.security.SecureRandom
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

fun randomCode()=ByteArray(16).also{SecureRandom().nextBytes(it)}.joinToString(""){"%02x".format(it)}
fun digest(secret:String,salt:String=randomCode()):String {
    val spec=PBEKeySpec(secret.toCharArray(),salt.toByteArray(),1300000,256)
    val key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec)
    return salt+":"+key.encoded.joinToString(""){"%02x".format(it)}
}
fun matches(secret:String,stored:String)=MessageDigest.isEqual(
    digest(secret,stored.substringBefore(":")).toByteArray(),stored.toByteArray())

@Composable fun field(label:String,initial:String="",private:Boolean=false):String{
    var value by remember(initial){mutableStateOf(initial)}
    OutlinedTextField(value,{value=it},Modifier.fillMaxWidth(),label={Text(label)},singleLine=true,
        shape=RoundedCornerShape(15.dp),visualTransformation=if(private) PasswordVisualTransformation() else VisualTransformation.None)
    return value
}

@Composable fun Access(vm:WattModel){
    var mode by rememberSaveable{mutableStateOf("Welcome back")}
    var error by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    val recovery=vm.recovery.collectAsStateWithLifecycle().value
    if(recovery!=null){
        Heading("Save your recovery code")
        Text("Keep this private. You need it to reset your local password. It will only appear once.")
        androidx.compose.foundation.text.selection.SelectionContainer{Text(recovery.second,fontWeight=FontWeight.Bold)}
        Action("I saved my code"){vm.session.value=recovery.first;vm.recovery.value=null}
        return
    }
    val signup=mode=="Create an account"
    val reset=mode=="Reset password"
    Hero("WattMate AI","Power smarter.\nLive better.","Private energy insights • Stored on this device")
    Heading(mode)
    val name=if(signup)field("Full name").trim() else ""
    val email=field("Email").trim().lowercase()
    val code=if(reset) field("Recovery code",private=true).trim() else ""
    val pass=key(mode){field(if(reset)"New password" else "Password",private=true)}
    Text(error,color=MaterialTheme.colorScheme.error)
    Action(if(busy)"Checking…" else mode,!busy){
        if(!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()||pass.length<8||signup&&name.isBlank()){
            error="Enter a valid email, name if required and at least 8 password characters."
        }else{
            busy=true
            scope.launch{
                try {
                    val old=vm.dao.account(email)
                    if(signup&&old!=null) error="Account already exists."
                    else if(signup||reset){
                        if(reset&&(old==null||!withContext(Dispatchers.Default){matches(code,old.recoveryHash)})){
                            error="Invalid account or recovery code."
                        }else{
                            val next=randomCode()
                            val user=withContext(Dispatchers.Default){Account(email,old?.name?:name,digest(pass),digest(next))}
                            if(signup)vm.dao.register(user) else vm.dao.update(user)
                            vm.recovery.value=user to next
                        }
                    }else if(old!=null&&withContext(Dispatchers.Default){matches(pass,old.passwordHash)}) vm.session.value=old
                    else error="Invalid email or password."
                } catch(e:Exception){ error="Could not access local account." } finally {busy=false}
            }
        }
    }
    listOf("Welcome back","Create an account","Reset password").filter{it!=mode}.forEach{
        TextButton({mode=it;error=""},enabled=!busy){Text(if(it=="Welcome back")"Log in" else it)}
    }
}

@Composable fun Setup(vm:WattModel,user:Account,done:()->Unit){
    var business by rememberSaveable{mutableStateOf(false)}
    Heading(if(business)"Set up your business" else "Set up your home",user.name)
    Row{listOf("Residential","Commercial").forEachIndexed{i,t->
        FilterChip(business==(i==1),{business=i==1},{Text(t)})
    }}
    val title=field(if(business)"Branch name" else "Home name")
    val location=field("Location")
    val meter=field("Meter ID","Main").trim()
    val info=field(if(business)"Business type and operating hours" else "Household size and home type")
    val rate=field("Illustrative rate ₹/kWh • editable",if(business)"9" else "7").toDoubleOrNull()
    var demo by remember{mutableStateOf(false)}
    Row(verticalAlignment=Alignment.CenterVertically){Checkbox(demo,{demo=it});Text("Use sample data for this property")}
    val scope=rememberCoroutineScope()
    var busy by remember{mutableStateOf(false)}
    Action("Open dashboard",!busy&&meter.isNotBlank()&&title.isNotBlank()&&info.isNotBlank()&&rate!=null&&rate>0&&rate.isFinite()){
        busy=true
        scope.launch {
            val id=vm.dao.create(Site(owner=user.email,title=title,business=business,details=listOf(location,info).filter{it.isNotBlank()}.joinToString(", "),rate=rate!!,sample=demo))
            vm.dao.add(Entry(site=id,kind="Meter",date=LocalDate.now().toString(),label=meter))
            if(demo){
                val now=LocalDate.now()
                for(i in 1..14){
                    val units=(200+i%4*24.0)*(if(business)5 else 1)
                    vm.dao.add(Entry(site=id,kind="Bill",date=YearMonth.now().minusMonths(i.toLong()).atDay(1).toString(),label="Sample",units=units,cost=units*rate!!,meter=meter))
                }
                for(i in 1..now.dayOfMonth){
                    vm.dao.add(Entry(site=id,kind="Usage",date=now.withDayOfMonth(i).toString(),label="Evening",units=(if(i==now.dayOfMonth)16.0 else 8.0+i%3)*(if(business)5 else 1),meter=meter))
                }
            }
            vm.selected.value=id;done()
        }
    }
}
