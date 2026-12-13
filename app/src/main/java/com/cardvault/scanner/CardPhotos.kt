package com.cardvault.scanner
import android.content.Context
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.util.UUID

/** Stores card images in app-private storage; SQLite holds only their filenames. */
class CardPhotos(private val context:Context){
 private val saved=File(context.filesDir,"card_photos").apply{mkdirs()}
 private val drafts=File(context.cacheDir,"card_photos").apply{mkdirs()}
 private fun valid(key:String)=key.matches(Regex("[a-f0-9-]{36}\\.jpg"))
 fun file(key:String):File?{
 if(!valid(key))return null
 return File(saved,key).takeIf{it.isFile}?:File(drafts,key).takeIf{it.isFile}
 }
 fun prepare(uri:Uri):String{
 val resolver=context.contentResolver
 val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
 resolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,bounds)}
 require(bounds.outWidth>0&&bounds.outHeight>0){"Invalid image"}
 var sample=1
 while(maxOf(bounds.outWidth,bounds.outHeight)/sample>1800)sample*=2
 val bitmap=resolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})}?:error("Could not open photo")
 val orientation=runCatching{resolver.openInputStream(uri)?.use{ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL)}}.getOrNull()
 val matrix=Matrix()
 when(orientation){
 ExifInterface.ORIENTATION_ROTATE_90->matrix.postRotate(90f)
 ExifInterface.ORIENTATION_ROTATE_180->matrix.postRotate(180f)
 ExifInterface.ORIENTATION_ROTATE_270->matrix.postRotate(270f)
 ExifInterface.ORIENTATION_FLIP_HORIZONTAL->matrix.postScale(-1f,1f)
 ExifInterface.ORIENTATION_FLIP_VERTICAL->matrix.postScale(1f,-1f)
 ExifInterface.ORIENTATION_TRANSPOSE->{matrix.postScale(-1f,1f);matrix.postRotate(270f)}
 ExifInterface.ORIENTATION_TRANSVERSE->{matrix.postScale(-1f,1f);matrix.postRotate(90f)}
 }
 val rotated=Bitmap.createBitmap(bitmap,0,0,bitmap.width,bitmap.height,matrix,true)
 val key=UUID.randomUUID().toString()+".jpg"
 try{File(drafts,key).outputStream().use{check(rotated.compress(Bitmap.CompressFormat.JPEG,85,it))};return key}
 finally{if(rotated!==bitmap)rotated.recycle();bitmap.recycle()}
 }
 fun commit(key:String){
 require(valid(key));val dest=File(saved,key)
 if(dest.isFile)return
 val src=File(drafts,key);check(src.isFile){"Card photo is missing"}
 val temp=File(saved,key+".tmp")
 try{src.copyTo(temp,overwrite=true);check(temp.renameTo(dest))}finally{temp.delete()}
 }
 fun discardDraft(key:String){if(valid(key))File(drafts,key).delete()}
 fun delete(key:String){if(valid(key)){File(saved,key).delete();discardDraft(key)}}
}