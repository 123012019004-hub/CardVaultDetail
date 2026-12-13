package com.cardvault.scanner

import android.app.AlertDialog
import android.content.Intent
import android.content.ClipData
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File

class MainActivity:ComponentActivity(){
 private lateinit var db:CardDb
 private lateinit var body:LinearLayout
 private val teal=Color.rgb(8,126,114)
 private val mime="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
 private val ocr by lazy{TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)}
 private var cameraUri:Uri?=null
 private var cameraPath:String?=null
 private val camera=registerForActivityResult(ActivityResultContracts.TakePicture()){ok->
 val uri=cameraUri
 if(ok && uri!=null)scan(uri,cameraPath) else cameraPath?.let{File(it).delete()}
 cameraUri=null;cameraPath=null
 }
 private val gallery=registerForActivityResult(ActivityResultContracts.GetContent()){uri->uri?.let{scan(it)}}
 private val export=registerForActivityResult(ActivityResultContracts.CreateDocument(mime)){uri->
 if(uri!=null)try{contentResolver.openOutputStream(uri,"wt")!!.use{ExcelWriter.write(it,db.all().reversed())};toast("Excel saved")}catch(e:Exception){toast(e.message.orEmpty())}
 }
 override fun onCreate(savedInstanceState:Bundle?){
 super.onCreate(savedInstanceState);db=CardDb(this)
 cameraUri=savedInstanceState?.getString("uri")?.let(Uri::parse);cameraPath=savedInstanceState?.getString("path")
 home()
 }
 override fun onSaveInstanceState(outState:Bundle){super.onSaveInstanceState(outState);outState.putString("uri",cameraUri?.toString());outState.putString("path",cameraPath)}
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun screen(title:String){
 val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(48),dp(16),dp(24));setBackgroundColor(Color.rgb(244,247,246))}
 root.addView(TextView(this).apply{text="CARDVAULT";textSize=16f;setTextColor(teal)})
 root.addView(TextView(this).apply{text=title;textSize=28f;setTextColor(Color.BLACK);setPadding(0,dp(8),0,dp(16))})
 val nav=LinearLayout(this)
 listOf("Scan" to {home()},"Contacts" to {contacts()},"Excel" to {excel()}).forEach{(label,action)->nav.addView(Button(this).apply{text=label;setOnClickListener{action()}},LinearLayout.LayoutParams(0,-2,1f))}
 root.addView(nav)
 val scroll=ScrollView(this);body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(0,dp(12),0,dp(12))};scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root)
 }
 private fun label(s:String){body.addView(TextView(this).apply{text=s;textSize=16f;setTextColor(Color.DKGRAY);setPadding(0,dp(8),0,dp(8))})}
 private fun button(s:String,action:()->Unit){body.addView(Button(this).apply{text=s;isAllCaps=false;setTextColor(Color.WHITE);setBackgroundTintList(android.content.res.ColorStateList.valueOf(teal));setOnClickListener{action()}})}
 private fun home(){screen("Scan a visiting card");label("${db.all().size} saved contacts • stored locally");label("Capture a clear card or select an image. Review extracted fields before saving.");button("Open camera"){try{val f=File.createTempFile("card_",".jpg",File(cacheDir,"camera").apply{mkdirs()});cameraPath=f.absolutePath;cameraUri=FileProvider.getUriForFile(this,"$packageName.files",f);camera.launch(cameraUri!!)}catch(e:Exception){toast(e.message.orEmpty())}};button("Import from gallery"){gallery.launch("image/*")};button("Enter manually"){verify(Card())}}
 private fun scan(uri:Uri,path:String?=null){screen("Reading card");label("Recognizing text on your device…");try{ocr.process(InputImage.fromFilePath(this,uri)).addOnSuccessListener{if(!isDestroyed)verify(CardParser.parse(it.text))}.addOnFailureListener{if(!isDestroyed){home();toast("OCR failed: "+it.message)}}.addOnCompleteListener{path?.let{File(it).delete()}}}catch(e:Exception){path?.let{File(it).delete()};home();toast(e.message.orEmpty())}}
 private fun verify(card:Card){screen("Verify contact");label("Correct any missing or inaccurate OCR fields.");val inputs=Card.labels.mapIndexed{i,s->label(s);EditText(this).apply{setText(card.fields[i]);hint=s;setSingleLine(i!=6);body.addView(this)}};button("Save contact & update Excel"){val updated=card.copy(fields=inputs.map{it.text.toString().trim()});if(updated.fields.all{it.isBlank()})toast("Enter at least one detail")else{val duplicate=db.all().any{it.id!=card.id&&((updated.fields[4].isNotBlank()&&it.fields[4].equals(updated.fields[4],true))||(updated.fields[3].isNotBlank()&&it.fields[3]==updated.fields[3]))};if(duplicate)AlertDialog.Builder(this).setTitle("Possible duplicate").setMessage("Save anyway?").setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->persist(updated)}.show()else persist(updated)}};if(card.raw.isNotBlank())button("View original OCR text"){AlertDialog.Builder(this).setMessage(card.raw).setPositiveButton("Close",null).show()}}
 private fun persist(card:Card){try{db.save(card);val ok=refresh();contacts();toast(if(ok)"Saved and Excel updated" else "Saved; Excel update failed. Export again.")}catch(e:Exception){toast(e.message.orEmpty())}}
 private fun refresh():Boolean{val tmp=File(filesDir,"visiting_cards.tmp");return try{tmp.outputStream().use{ExcelWriter.write(it,db.all().reversed())};check(tmp.renameTo(File(filesDir,"visiting_cards.xlsx")));true}catch(e:Exception){tmp.delete();false}}
 private fun contacts(){screen("Saved contacts");val search=EditText(this).apply{hint="Search name, company or phone";setSingleLine()};body.addView(search);val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};body.addView(list);val all=db.all()
 fun render(q:String){list.removeAllViews();val filtered=all.filter{c->c.fields.any{it.contains(q,true)}};list.addView(TextView(this).apply{text="${filtered.size} contacts"});filtered.forEach{c->list.addView(TextView(this).apply{text=c.fields.filter{it.isNotBlank()}.joinToString("\n");textSize=16f;setPadding(0,dp(16),0,dp(4))});list.addView(Button(this).apply{text="Edit";setOnClickListener{verify(c)}});list.addView(Button(this).apply{text="Delete";setOnClickListener{AlertDialog.Builder(this@MainActivity).setTitle("Delete contact?").setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->db.delete(c.id);refresh();contacts()}.show()}})}}
 search.addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){render(s.toString())};override fun afterTextChanged(s:android.text.Editable?){} });render("")
 }
 private fun excel(){screen("Excel workspace");label("${db.all().size} records • all ten contact fields");button("Download Excel"){export.launch("Visiting_Cards.xlsx")};button("Share Excel"){try{val f=File(File(cacheDir,"exports").apply{mkdirs()},"Visiting_Cards.xlsx");f.outputStream().use{ExcelWriter.write(it,db.all().reversed())};val uri=FileProvider.getUriForFile(this,"$packageName.files",f);startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type=mime;putExtra(Intent.EXTRA_STREAM,uri);clipData=ClipData.newRawUri("Excel",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"Share Excel"))}catch(e:Exception){toast(e.message.orEmpty())}};label("The internal Excel copy updates on save or delete. Exported copies are snapshots.")}
 private fun toast(s:String){Toast.makeText(this,s,Toast.LENGTH_LONG).show()}
}
