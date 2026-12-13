package com.cardvault.scanner
data class Card(val id: Long = 0, val fields: List<String> = List(10) { "" }, val raw: String = "", val created: Long = System.currentTimeMillis()) {
 companion object {
 val labels = listOf("Name","Designation","Company","Mobile","Email","Website","Address","City","State","PIN Code")
 val keys = listOf("name","designation","company","mobile","email","website","address","city","state","pin")
 }
 init { require(fields.size == 10) }
}
object CardParser {
 private val email = Regex("[A-Z0-9._%+\\-]+@[A-Z0-9.\\-]+\\.[A-Z]{2,}", RegexOption.IGNORE_CASE)
 private val web = Regex("(?:https?://|www\\.)[^\\s,;]+|(?<![@\\w])(?:[a-z0-9-]+\\.)+(?:com|in|org|net|co|io|biz|ai)(?:/[^\\s,;]*)?(?![\\w@])", RegexOption.IGNORE_CASE)
 private val phone = Regex("(?<!\\d)(?:\\+?\\d{1,3}[ .-]?)?(?:\\(?\\d{2,5}\\)?[ .-]?)?\\d{3,5}[ .-]?\\d{4,5}(?!\\d)")
 private val pin = Regex("(?<![\\d-])([1-9]\\d{5})(?![\\d-])")
 private val role = Regex("\\b(ceo|cto|cfo|founder|director|manager|engineer|executive|consultant|president|proprietor|partner|architect|officer|specialist|head|designer|doctor|professor|secretary|chairman)\\b", RegexOption.IGNORE_CASE)
 private val firm = Regex("\\b(pvt|private|limited|ltd|llp|inc|corp|corporation|enterprises|industries|technologies|solutions|services|systems|associates|company|group|traders|exports|agency|bank|hospital|university)\\b",RegexOption.IGNORE_CASE)
 private val street = Regex("\\b(road|rd|street|st|nagar|lane|avenue|floor|building|plot|door|block|sector|phase|industrial|district|complex|colony|highway)\\b",RegexOption.IGNORE_CASE)
 private val cities = "Chennai,Bengaluru,Bangalore,Mumbai,New Delhi,Delhi,Hyderabad,Kolkata,Pune,Coimbatore,Tiruchirappalli,Trichy,Thanjavur,Madurai,Salem,Tiruppur,Erode,Kochi,Ahmedabad,Surat,Jaipur,Lucknow,Noida,Gurugram,Visakhapatnam,Mysuru,Vellore,Tirunelveli,Puducherry,Hosur,Navi Mumbai,Thane".split(",")
 private val states = "Tamil Nadu,Karnataka,Kerala,Andhra Pradesh,Telangana,Maharashtra,Gujarat,Rajasthan,Uttar Pradesh,Madhya Pradesh,West Bengal,Punjab,Haryana,Odisha,Bihar,Assam,Goa,Jharkhand,Chhattisgarh,Uttarakhand,Himachal Pradesh,Delhi,Puducherry,Jammu and Kashmir,Sikkim,Tripura,Manipur,Meghalaya,Mizoram,Nagaland,Arunachal Pradesh".split(",")
 private fun locate(s:String, choices:List<String>) = choices.sortedByDescending{it.length}.firstOrNull{Regex("\\b"+Regex.escape(it)+"\\b",RegexOption.IGNORE_CASE).containsMatchIn(s)}.orEmpty()
 private fun label(line:String,names:String) = Regex("^(?:"+names+")\\s*[:–-]\\s*(.+)$",RegexOption.IGNORE_CASE).find(line)?.groupValues?.get(1)?.trim()
 private fun labeled(lines:List<String>,names:String) = lines.firstNotNullOfOrNull{label(it,names)}.orEmpty()
 fun parse(raw:String):Card {
 val lines=raw.lines().map{it.trim()}.filter{it.isNotBlank()}
 val emails=email.findAll(raw).map{it.value}.distinct().joinToString("; ")
 val noEmail=email.replace(raw," ")
 val sites=web.findAll(noEmail).map{it.value.trimEnd('.',')',']')}.distinct().joinToString("; ")
 val phones=phone.findAll(web.replace(noEmail," ")).map{it.value.trim()}.filter{it.count(Char::isDigit) in 10..15}.distinct().joinToString("; ")
 val locations=lines.filter{street.containsMatchIn(it)||locate(it,cities+states).isNotEmpty()||(pin.containsMatchIn(it)&&!phone.containsMatchIn(it))||label(it,"address|city|state|pin(?: code)?|postal code")!=null}
 val address=locations.joinToString(", ")
 val clean=lines.filter{it !in locations && !email.containsMatchIn(it)&&!web.containsMatchIn(it)&&!phone.containsMatchIn(it)&&!Regex("^(tel|mob|mobile|fax|phone|email|website|contact)\\b",RegexOption.IGNORE_CASE).containsMatchIn(it)}
 val designation=labeled(lines,"designation|title|position").ifBlank{clean.firstOrNull{role.containsMatchIn(it)}.orEmpty()}
 val company=labeled(lines,"company|organization|organisation").ifBlank{clean.firstOrNull{it!=designation&&firm.containsMatchIn(it)}.orEmpty()}
 val name=labeled(lines,"name").ifBlank{clean.firstOrNull{it!=designation&&it!=company&&!role.containsMatchIn(it)&&!firm.containsMatchIn(it)&&it.count(Char::isLetter)>=3&&it.none(Char::isDigit)&&it.split(Regex("\\s+")).size in 2..5}.orEmpty()}
 return Card(fields=listOf(name,designation,company,phones,emails,sites,address,labeled(lines,"city").ifBlank{locate(address,cities)},labeled(lines,"state").ifBlank{locate(address,states)},labeled(lines,"pin(?: code)?|postal code").ifBlank{pin.findAll(address).lastOrNull()?.value.orEmpty()}),raw=raw)
 }
}