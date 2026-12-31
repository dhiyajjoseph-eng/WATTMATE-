package com.example.wattmateai

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.*

data class Fields(val start:String="",val end:String="",val units:String="",val cost:String="",val period:String="")
fun extract(text:String):Fields {
    fun number(keys:String)=Regex("(?i)(?:$keys)\\s*[:₹=-]?\\s*(?:rs\\.?|inr)?\\s*([0-9,]+(?:\\.[0-9]+)?)")
        .find(text)?.groupValues?.get(1)?.replace(",","").orEmpty()
    val period=Regex("(?i)(?:bill(?:ing)? (?:month|period)|period)\\s*[:=-]?\\s*([^\\n]+)").find(text)?.groupValues?.get(1).orEmpty()
    return Fields(number("previous reading|opening reading|prev reading"),
        number("current reading|present reading|closing reading"),
        number("units consumed|consumption|total units|units|kwh"),
        number("amount due|total payable|bill amount|total amount|net payable"),period)
}
suspend fun scan(context:Context,uri:Uri)=withContext(Dispatchers.IO){
    val resolver=context.contentResolver
    val client=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    suspend fun recognize(input:InputImage)=suspendCoroutine<String>{cont->
        client.process(input).addOnSuccessListener{cont.resume(it.text)}.addOnFailureListener{cont.resumeWithException(it)}
    }
    try{
        if(resolver.getType(uri)=="application/pdf"){
            resolver.openFileDescriptor(uri,"r")!!.use{fd->
                PdfRenderer(fd).use{pdf->
                    val result=StringBuilder()
                    for(i in 0 until pdf.pageCount){
                        pdf.openPage(i).use{page->
                            val scale=2300f/maxOf(page.width,page.height)
                            val bitmap=Bitmap.createBitmap((page.width*scale).toInt(),(page.height*scale).toInt(),Bitmap.Config.ARGB_8888)
                            try {
                                bitmap.eraseColor(Color.WHITE)
                                page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                result.appendLine(recognize(InputImage.fromBitmap(bitmap,0)))
                            } finally {bitmap.recycle()}
                        }
                    }
                    result.toString()
                }
            }
        }else recognize(InputImage.fromFilePath(context,uri))
    }finally{client.close()}
}
fun mismatch(start:Double,end:Double,units:Double)=end<start||kotlin.math.abs(end-start-units)>0.01
