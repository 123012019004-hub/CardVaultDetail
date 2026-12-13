package com.cardvault.scanner
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
object ExcelWriter {
 private fun escape(s:String)=s.take(32767).filter{it=='\n'||it=='\r'||it=='\t'||it>=' '}.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;")
 fun write(out:OutputStream,cards:List<Card>){
 require(cards.size<=1048575)
 ZipOutputStream(out).use{zip->
 fun entry(name:String,xml:String){zip.putNextEntry(ZipEntry(name));zip.write(xml.toByteArray(Charsets.UTF_8));zip.closeEntry()}
 entry("[Content_Types].xml","""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""")
 entry("_rels/.rels","""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
 entry("xl/workbook.xml","""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Visiting Cards" sheetId="1" r:id="rId1"/></sheets></workbook>""")
 entry("xl/_rels/workbook.xml.rels","""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""")
 val sheet=buildString{
 append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews><cols><col min="1" max="6" width="25" customWidth="1"/><col min="7" max="7" width="55" customWidth="1"/><col min="8" max="10" width="18" customWidth="1"/></cols><sheetData>""")
 (listOf(Card.labels)+cards.map{it.fields}).forEachIndexed{r,fields->
 append("<row r=\""+(r+1)+"\">")
 fields.forEachIndexed{c,value->append("<c r=\""+('A'+c)+(r+1)+"\" t=\"inlineStr\"><is><t xml:space=\"preserve\">"+escape(value)+"</t></is></c>")}
 append("</row>")
 }
 append("</sheetData><autoFilter ref=\"A1:J"+(cards.size+1)+"\"/></worksheet>")
 }
 entry("xl/worksheets/sheet1.xml",sheet)
 }
 }
}