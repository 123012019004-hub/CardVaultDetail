package com.cardvault.scanner
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
class CardDb(context:Context): SQLiteOpenHelper(context,"cards.db",null,1) {
 override fun onCreate(db:SQLiteDatabase) {
 db.execSQL("CREATE TABLE cards (id INTEGER PRIMARY KEY AUTOINCREMENT, "+Card.keys.joinToString(", "){it+" TEXT NOT NULL"}+", raw TEXT NOT NULL, created INTEGER NOT NULL)")
 }
 override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int){error("No migration defined")}
 fun save(card:Card):Long {
 val v=ContentValues().apply{Card.keys.forEachIndexed{i,key->put(key,card.fields[i])};put("raw",card.raw);put("created",card.created)}
 if(card.id==0L)return writableDatabase.insertOrThrow("cards",null,v)
 check(writableDatabase.update("cards",v,"id=?",arrayOf(card.id.toString()))==1)
 return card.id
 }
 fun all():List<Card> = readableDatabase.query("cards",null,null,null,null,null,"created DESC, id DESC").use{c->
 buildList{while(c.moveToNext())add(Card(c.getLong(c.getColumnIndexOrThrow("id")),Card.keys.map{c.getString(c.getColumnIndexOrThrow(it))},c.getString(c.getColumnIndexOrThrow("raw")),c.getLong(c.getColumnIndexOrThrow("created"))))}
 }
 fun delete(id:Long){writableDatabase.delete("cards","id=?",arrayOf(id.toString()))}
}