package com.cardvault.scanner
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
@RunWith(AndroidJUnit4::class)
class CardPhotoTest {
 @Test fun photoStorageAndReplacement(){
 val context=ApplicationProvider.getApplicationContext<Context>()
 val source=File.createTempFile("sample",".jpg",context.cacheDir)
 val bitmap=Bitmap.createBitmap(300,180,Bitmap.Config.ARGB_8888)
 source.outputStream().use{bitmap.compress(Bitmap.CompressFormat.JPEG,85,it)};bitmap.recycle()
 val store=CardPhotos(context);val db=CardDb(context)
 val first=store.prepare(Uri.fromFile(source));val second=store.prepare(Uri.fromFile(source))
 store.commit(first);store.commit(second)
 val id=db.save(Card(fields=List(10){if(it==0)"Example" else ""},photo=first))
 try{assertEquals(first,db.all().first{it.id==id}.photo);assertTrue(store.file(first)!!.isFile)
 val old=db.all().first{it.id==id};db.save(old.copy(photo=second));store.delete(first)
 assertEquals(second,db.all().first{it.id==id}.photo);assertEquals("Example",db.all().first{it.id==id}.fields[0]);assertNull(store.file(first))
 }finally{db.delete(id);store.delete(first);store.delete(second);source.delete();db.close()}
 }
}