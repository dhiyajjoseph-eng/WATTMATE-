package com.example.wattmateai

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class Account(@PrimaryKey val email:String, val name:String, val passwordHash:String, val recoveryHash:String)

@Entity
data class Site(@PrimaryKey(autoGenerate=true) val id:Long=0, val owner:String, val title:String,
    val business:Boolean, val details:String, val rate:Double, val fixed:Double=0.0,
    val budget:Double=2000.0, val target:Double=300.0, val spike:Double=25.0,
    val spend:Double=1800.0, val sample:Boolean=false)

@Entity
data class Entry(@PrimaryKey(autoGenerate=true) val id:Long=0, val site:Long, val kind:String,
    val date:String, val label:String, val units:Double=0.0, val cost:Double=0.0,
    val meter:String="", val note:String="", val seen:Boolean=false)

@Dao
interface Ledger {
    @Query("SELECT * FROM Account WHERE email=:email") suspend fun account(email:String):Account?
    @Insert suspend fun register(value:Account)
    @Update suspend fun update(value:Account)
    @Insert suspend fun create(value:Site):Long
    @Update suspend fun edit(value:Site)
    @Query("SELECT * FROM Site WHERE owner=:email ORDER BY id") fun sites(email:String):Flow<List<Site>>
    @Query("SELECT * FROM Entry WHERE site IN (SELECT id FROM Site WHERE owner=:email) ORDER BY date DESC,id DESC")
    fun entries(email:String):Flow<List<Entry>>
    @Insert suspend fun add(vararg items:Entry)
    @Update suspend fun mark(value:Entry)
}

@Database(entities=[Account::class,Site::class,Entry::class],version=1,exportSchema=false)
abstract class WattDb:RoomDatabase() { abstract fun ledger():Ledger }

fun Site.price(kwh:Double)=fixed+rate*kwh
