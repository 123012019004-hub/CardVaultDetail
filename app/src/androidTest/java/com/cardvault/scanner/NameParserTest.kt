package com.cardvault.scanner
import org.junit.Test
import org.junit.Assert.assertEquals
class NameParserTest {
 @Test fun leadingInitial(){assertEquals("M. Charles",CardParser.parse("Scigenics India Pvt Ltd\nM. Charles\nSales Manager\ncharles@example.com").fields[0])}
 @Test fun trailingInitial(){assertEquals("Alan Christ C",CardParser.parse("Example Technologies\nAlan Christ C\nEngineer").fields[0])}
 @Test fun compactInitial(){assertEquals("M. Charles",CardParser.parse("M.Charles\nManager").fields[0])}
 @Test fun multipleInitials(){assertEquals("A. B. Kumar",CardParser.parse("A.B.Kumar\nDirector").fields[0])}
 @Test fun explicitName(){assertEquals("R. Kumar",CardParser.parse("Name: R.Kumar\nCompany: Example").fields[0])}
 @Test fun noInitial(){assertEquals("Jane Example",CardParser.parse("Jane Example\nSales Manager").fields[0])}
}