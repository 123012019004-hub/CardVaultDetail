package com.cardvault.scanner

import android.app.AlertDialog
import android.content.Intent
import android.content.ClipData
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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
 private val teal=Color.rgb(15,118,110)
 private val ink=Color.rgb(20,43,48)
 private val muted=Color.rgb(83,108,113)
 private val surface=Color.rgb(240,246,246)
 private val white=Color.WHITE
 private val pale=Color.rgb(220,244,239)
 private val line=Color.rgb(211,227,227)
 private val mime="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
 private val ocr by lazy{TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)}
 private var photoTarget:Long=0
 private lateinit var photos:CardPhotos
 private var cameraUri:Uri?=null
 private var cameraPath:String?=null
 private val camera=registerForActivityResult(ActivityResultContracts.TakePicture()){ok->
 val uri=cameraUri
 if(ok && uri!=null)receivePhoto(uri,cameraPath) else cameraPath?.let{File(it).delete()}
 photoTarget=0
 cameraUri=null;cameraPath=null
 }
 private val gallery=registerForActivityResult(ActivityResultContracts.GetContent()){uri->uri?.let{receivePhoto(it)};photoTarget=0}
 private val export=registerForActivityResult(ActivityResultContracts.CreateDocument(mime)){uri->
 if(uri!=null)try{contentResolver.openOutputStream(uri,"wt")!!.use{ExcelWriter.write(it,db.all().reversed())};toast("Excel saved")}catch(e:Exception){toast(e.message.orEmpty())}
 }
 override fun onCreate(savedInstanceState:Bundle?){
 super.onCreate(savedInstanceState);db=CardDb(this);photos=CardPhotos(this);photoTarget=savedInstanceState?.getLong("target")?:0L
 cameraUri=savedInstanceState?.getString("uri")?.let(Uri::parse);cameraPath=savedInstanceState?.getString("path")
 home()
 }
 override fun onSaveInstanceState(outState:Bundle){super.onSaveInstanceState(outState);outState.putString("uri",cameraUri?.toString());outState.putString("path",cameraPath);outState.putLong("target",photoTarget)}
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun rounded(color:Int,r:Int=20,stroke:Int?=null)=GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat();stroke?.let{setStroke(dp(1),it)}}
 private fun ripple(color:Int,r:Int=16)=RippleDrawable(ColorStateList.valueOf(0x220F766E),rounded(color,r),rounded(Color.WHITE,r))
 private fun text(value:String,size:Float=16f,color:Int=ink,bold:Boolean=false)=TextView(this).apply{
 text=value;textSize=size;setTextColor(color);if(bold)typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
 }
 private fun add(parent:LinearLayout,view:View,top:Int=0,bottom:Int=0){
 parent.addView(view,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(top);bottomMargin=dp(bottom)})
 }
 private fun panel(parent:LinearLayout,color:Int=white):LinearLayout{
 val p=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=rounded(color,24);setPadding(dp(18),dp(18),dp(18),dp(18))}
 add(parent,p,8,8);return p
 }
 private fun action(parent:LinearLayout,title:String,primary:Boolean=true,run:()->Unit){
 val v=Button(this).apply{isAllCaps=false;text=title;textSize=15f;typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL);setTextColor(if(primary)white else teal);background=ripple(if(primary)teal else pale);minHeight=dp(52);setPadding(dp(16),dp(12),dp(16),dp(12));setOnClickListener{run()};stateListAnimator=null}
 add(parent,v,6,6)
 }
 private fun screen(title:String,tab:Int=0){
 val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(surface)}
 ViewCompat.setOnApplyWindowInsetsListener(root){v,insets->val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime());v.setPadding(0,bars.top,0,bars.bottom);insets}
 val header=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(22),dp(14),dp(22),dp(10))}
 val brand=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
 val logo=ImageView(this).apply{setImageResource(R.drawable.clay_house);scaleType=ImageView.ScaleType.FIT_CENTER;contentDescription="Clay House logo"}
 brand.addView(logo,LinearLayout.LayoutParams(dp(48),dp(40)))
 val brandName=text("ClayHome vCard",18f,teal,true).apply{setPadding(dp(10),0,0,0)}
 brand.addView(brandName);add(header,brand)
 add(header,text(title,30f,ink,true),8)
 root.addView(header)
 val scroll=ScrollView(this).apply{isFillViewport=true;clipToPadding=false}
 body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(4),dp(20),dp(20))}
 scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
 val nav=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;setBackgroundColor(white);setPadding(dp(10),dp(10),dp(10),dp(10))}
 listOf("Scan" to {home()},"Contacts" to {contacts()},"Excel" to {excel()}).forEachIndexed{i,(title,run)->
 val b=Button(this).apply{text=listOf("▣  ","●  ","▤  ")[i]+title;isAllCaps=false;textSize=13f;setTextColor(if(i==tab)teal else muted);background=ripple(if(i==tab)pale else white);minHeight=dp(52);stateListAnimator=null;setOnClickListener{run()}}
 nav.addView(b,LinearLayout.LayoutParams(0,-2,1f).apply{marginStart=dp(3);marginEnd=dp(3)})
 }
 root.addView(nav);setContentView(root);ViewCompat.requestApplyInsets(root)
 }
 private fun label(s:String){add(body,text(s,15f,muted),8,6)}
 private fun button(s:String,run:()->Unit){action(body,s,true,run)}
 private fun launchCamera(target:Long=0){
 photoTarget=target
 try{val f=File.createTempFile("card_",".jpg",File(cacheDir,"camera").apply{mkdirs()});cameraPath=f.absolutePath;cameraUri=FileProvider.getUriForFile(this,"$packageName.files",f);camera.launch(cameraUri!!)}catch(e:Exception){toast(e.message.orEmpty())}
 }
 private fun home(){
 screen("Your card scanner")
 val hero=panel(body);hero.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(0xFF103D46.toInt(),0xFF0F766E.toInt())).apply{cornerRadius=dp(26).toFloat()}
 add(hero,text("SMART SCAN  •  OFFLINE OCR",12f,0xFFB5F5DF.toInt(),true))
 add(hero,text("From paper to\npossibilities.",29f,white,true),10)
 add(hero,text("Turn a business card into a saved contact in seconds.",15f,0xFFD7F2EC.toInt()),8,12)
 val stats=panel(body);add(stats,text(db.all().size.toString(),34f,teal,true));add(stats,text("Saved contacts  •  Private on this device",14f,muted),4)
 add(body,text("Add a contact",20f,ink,true),12,4)
 val tools=panel(body);action(tools,"▣   Scan with camera"){launchCamera()};action(tools,"Import from gallery",false){photoTarget=0;gallery.launch("image/*")};action(tools,"Enter details manually",false){verify(Card())}
 val tip=panel(body,pale);add(tip,text("Quick tip",16f,teal,true));add(tip,text("Use good lighting and keep all four edges of the card visible. Verify the extracted details before saving.",14f,ink),6)
 }
 private fun receivePhoto(uri:Uri,path:String?=null){
 val target=photoTarget
 val key=try{photos.prepare(uri)}catch(e:Exception){path?.let{File(it).delete()};toast("Unable to save photo: "+e.message);return}
 if(target!=0L){
 try{val existing=db.all().firstOrNull{it.id==target}?:error("Contact no longer exists");persist(existing.copy(photo=key))}
 catch(e:Exception){photos.discardDraft(key);toast(e.message.orEmpty())}
 finally{path?.let{File(it).delete()}}
 }else scan(uri,path,key)
 }
 private fun photoPreview(parent:LinearLayout,key:String,height:Int=180){
 if(key.isBlank())return
 val file=photos.file(key)?:return
 val bitmap=BitmapFactory.decodeFile(file.absolutePath)?:return
 val image=ImageView(this).apply{setImageBitmap(bitmap);scaleType=ImageView.ScaleType.FIT_CENTER;adjustViewBounds=true;maxHeight=dp(height);background=rounded(surface,12);contentDescription="Saved visiting card photo";setOnClickListener{
 val large=ImageView(this@MainActivity).apply{setImageBitmap(bitmap);scaleType=ImageView.ScaleType.FIT_CENTER;adjustViewBounds=true;contentDescription="Full visiting card"}
 AlertDialog.Builder(this@MainActivity).setTitle("Visiting card photo").setView(large).setPositiveButton("Close",null).show()
 }}
 add(parent,image,8,8)
 }
 private fun replacePhoto(card:Card){
 AlertDialog.Builder(this).setTitle("Update card photo").setItems(arrayOf("Take new photo","Choose from gallery")){_,which->
 if(which==0)launchCamera(card.id)else{photoTarget=card.id;gallery.launch("image/*")}
 }.show()
 }
 private fun scan(uri:Uri,path:String?=null,key:String){
 screen("Reading card");val loading=panel(body);add(loading,ProgressBar(this));add(loading,text("Recognizing text securely on your device…",16f,muted),12);photoPreview(loading,key,120)
 try{ocr.process(InputImage.fromFilePath(this,uri)).addOnSuccessListener{if(!isDestroyed)verify(CardParser.parse(it.text).copy(photo=key))}
 .addOnFailureListener{if(!isDestroyed){verify(Card(photo=key));toast("OCR failed. Enter details manually.")}}
 .addOnCompleteListener{path?.let{File(it).delete()}}}
 catch(e:Exception){path?.let{File(it).delete()};verify(Card(photo=key));toast("OCR failed. Enter details manually.")}
 }
 private fun verify(card:Card){screen("Verify contact");val note=panel(body,pale);add(note,text("REVIEW BEFORE SAVING",12f,teal,true));add(note,text("Correct any missing or inaccurate OCR fields.",15f,ink),6)
 if(card.photo.isNotBlank()){val photoPanel=panel(body);add(photoPanel,text("Original card photo",16f,ink,true));photoPreview(photoPanel,card.photo)}
 val form=panel(body);val inputs=Card.labels.mapIndexed{i,s->
 add(form,text(s,13f,ink,true),12,4)
 EditText(this).apply{setText(card.fields[i]);hint=s;setSingleLine(i!=6);setTextColor(ink);setHintTextColor(muted);textSize=16f;background=rounded(surface,12,line);setPadding(dp(14),dp(12),dp(14),dp(12));minHeight=dp(52);add(form,this,0,4)}
 };button("Save contact & update Excel"){val updated=card.copy(fields=inputs.map{it.text.toString().trim()});if(updated.fields.all{it.isBlank()})toast("Enter at least one detail")else{val duplicate=db.all().any{it.id!=card.id&&((updated.fields[4].isNotBlank()&&it.fields[4].equals(updated.fields[4],true))||(updated.fields[3].isNotBlank()&&it.fields[3]==updated.fields[3]))};if(duplicate)AlertDialog.Builder(this).setTitle("Possible duplicate").setMessage("Save anyway?").setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->persist(updated)}.show()else persist(updated)}};if(card.raw.isNotBlank())button("View original OCR text"){AlertDialog.Builder(this).setMessage(card.raw).setPositiveButton("Close",null).show()}}
 private fun persist(card:Card){
 val old=if(card.id==0L)null else db.all().firstOrNull{it.id==card.id}
 try{
 if(card.photo.isNotBlank())photos.commit(card.photo)
 db.save(card)
 if(old!=null&&old.photo.isNotBlank()&&old.photo!=card.photo)photos.delete(old.photo)
 photos.discardDraft(card.photo)
 val ok=refresh();contacts();toast(if(ok)"Saved and Excel updated" else "Saved; Excel update failed. Export again.")
 }catch(e:Exception){toast(e.message.orEmpty())}
 }
 private fun refresh():Boolean{val tmp=File(filesDir,"visiting_cards.tmp");return try{tmp.outputStream().use{ExcelWriter.write(it,db.all().reversed())};check(tmp.renameTo(File(filesDir,"visiting_cards.xlsx")));true}catch(e:Exception){tmp.delete();false}}
 private fun contacts(){
 screen("Your contacts",1)
 val search=EditText(this).apply{hint="Search name, company or phone";setSingleLine();textSize=15f;setTextColor(ink);setHintTextColor(muted);background=rounded(white,18,line);setPadding(dp(16),dp(14),dp(16),dp(14))}
 add(body,search,8,8)
 val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};add(body,list);val all=db.all()
 fun render(q:String){
 list.removeAllViews();val filtered=all.filter{c->c.fields.any{it.contains(q,true)}}
 add(list,text("${filtered.size} contacts",14f,muted,true),8,4)
 if(filtered.isEmpty()){val p=panel(list);add(p,text("No contacts found",20f,ink,true));add(p,text("Scan a new card or try a different search.",15f,muted),8);action(p,"Scan a card"){home()}}
 filtered.forEach{c->
 val p=panel(list);val name=c.fields[0].ifBlank{c.fields[2].ifBlank{"Unnamed contact"}}
 val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
 val avatar=text(name.take(1).uppercase(),24f,teal,true).apply{gravity=Gravity.CENTER;background=rounded(pale,24)}
 row.addView(avatar,LinearLayout.LayoutParams(dp(48),dp(48)))
 val titles=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),0,0,0)}
 add(titles,text(name,19f,ink,true));add(titles,text(listOf(c.fields[1],c.fields[2]).filter{it.isNotBlank()}.joinToString(" • "),14f,muted),4)
 row.addView(titles,LinearLayout.LayoutParams(0,-2,1f));add(p,row)
 listOf(3,4,5,6,7,8,9).forEach{i->if(c.fields[i].isNotBlank())add(p,text(Card.labels[i]+"  ·  "+c.fields[i],14f,muted),7)}
 if(c.photo.isNotBlank())photoPreview(p,c.photo,160)else add(p,text("No card photo saved",13f,muted),8)
 action(p,if(c.photo.isBlank())"Add card photo" else "Replace card photo",false){replacePhoto(c)}
 action(p,"Edit details",false){verify(c)}
 action(p,"Delete contact",false){AlertDialog.Builder(this).setTitle("Delete contact?").setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->db.delete(c.id);photos.delete(c.photo);refresh();contacts()}.show()}
 }
 }
 search.addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){render(s.toString())};override fun afterTextChanged(s:android.text.Editable?){} });render("")
 }
 private fun excel(){screen("Excel workspace",2);val summary=panel(body,pale);add(summary,text("XLSX  /  SPREADSHEET",12f,teal,true));add(summary,text("${db.all().size} saved records",28f,ink,true),8);add(summary,text("10 columns • Microsoft Excel compatible",14f,muted),6);button("Download Excel"){export.launch("ClayHome_Visiting_Cards.xlsx")};button("Share Excel"){try{val f=File(File(cacheDir,"exports").apply{mkdirs()},"ClayHome_Visiting_Cards.xlsx");f.outputStream().use{ExcelWriter.write(it,db.all().reversed())};val uri=FileProvider.getUriForFile(this,"$packageName.files",f);startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type=mime;putExtra(Intent.EXTRA_STREAM,uri);clipData=ClipData.newRawUri("Excel",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"Share Excel"))}catch(e:Exception){toast(e.message.orEmpty())}};label("The internal Excel copy updates on save or delete. Exported copies are snapshots.")}
 private fun toast(s:String){Toast.makeText(this,s,Toast.LENGTH_LONG).show()}
}
