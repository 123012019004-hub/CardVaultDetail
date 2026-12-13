package com.cardvault.scanner
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class CardVaultTest {
 @Test fun launch(){ActivityScenario.launch(MainActivity::class.java).use{scenario->scenario.onActivity{assertFalse(it.isFinishing)}}}
 @Test fun ocr(){
 val image=Bitmap.createBitmap(1200,500,Bitmap.Config.ARGB_8888)
 val canvas=Canvas(image);canvas.drawColor(Color.WHITE)
 val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.BLACK;textSize=48f}
 listOf("Jane Example","Sales Manager","Example Technologies","jane@example.com","Chennai, Tamil Nadu 600001").forEachIndexed{i,line->canvas.drawText(line,30f,75f+i*80f,p)}
 val client=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
 try{val result=Tasks.await(client.process(InputImage.fromBitmap(image,0)),60,TimeUnit.SECONDS)
 assertTrue(result.text,result.text.contains("jane@example.com",true))
 assertEquals("jane@example.com",CardParser.parse(result.text).fields[4])
 }finally{client.close();image.recycle()}
 }
 @Test fun storageAndExcel(){
 val context=ApplicationProvider.getApplicationContext<Context>()
 val db=CardDb(context)
 val card=CardParser.parse("Jane Example\nSales Manager\nExample Technologies\n9876543210\njane@example.com\nChennai, Tamil Nadu 600001")
 assertEquals("Jane Example",card.fields[0]);assertEquals("jane@example.com",card.fields[4])
 val id=db.save(card)
 try{
 val saved=db.all().first{it.id==id};assertEquals(card.fields,saved.fields)
 db.save(saved.copy(fields=saved.fields.mapIndexed{i,v->if(i==0)"Edited & Example" else v}))
 val out=ByteArrayOutputStream();ExcelWriter.write(out,db.all())
 var xml=""
 ZipInputStream(ByteArrayInputStream(out.toByteArray())).use{zip->while(true){val entry=zip.nextEntry?:break;if(entry.name=="xl/worksheets/sheet1.xml")xml=zip.readBytes().toString(Charsets.UTF_8)}}
 assertTrue(xml.contains("Edited &amp; Example"));assertTrue(xml.contains("jane@example.com"))
 }finally{db.delete(id);assertFalse(db.all().any{it.id==id});db.close()}
 }
}