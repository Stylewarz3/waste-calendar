package io.github.wastecalendar;
import java.time.*;import java.util.*;
public class WasteTest {
 static Map<String,Object> event(Object date,String title){Map<String,Object> m=new HashMap<>();m.put("start",date);m.put("summary",title);return m;}
 public static void main(String[] args){LocalDate today=LocalDate.parse("2026-12-14");ZoneId zone=ZoneId.of("Europe/Berlin");List<Map<String,Object>> rows=WastePlugin.normalize(Arrays.asList(event("2026-12-24","Papierbehälter"),event("2026-12-15","Restabfallbehälter"),event("2026-12-14","Gelbe Tonne"),event("2026-12-21","Biotonne"),event("2026-12-28","Gelbe Tonne"),event("2026-12-14","Gelbe Tonne"),event("2026-12-13","Restmüll"),event(Collections.singletonMap("date","2026-12-29"),"Restabfallbehälter"),event("bad","Gelbe Tonne")),today,zone);
 if(rows.size()!=6||!rows.get(0).get("relative").equals("Heute")||!rows.get(1).get("relative").equals("Morgen")||!rows.get(3).get("kind").equals("paper")||!rows.get(4).get("first").equals(false)||!rows.get(5).get("first").equals(false))throw new AssertionError(rows);
 if(!WastePlugin.day("2026-12-14T23:30:00Z",zone).equals(today.plusDays(1)))throw new AssertionError("timezone");
 Map<String,Object> waste=new HashMap<>();waste.put("entity","calendar.abfall");waste.put("name","Abfallkalender");
 Map<String,Object> family=new HashMap<>();family.put("entity","calendar.family");family.put("name","Family");
 Map<String,Object> second=new HashMap<>();second.put("entity","calendar.waste");second.put("name","Waste");
 if(!WastePlugin.choose(Arrays.asList(family,waste),"").equals("calendar.abfall"))throw new AssertionError("automatic selection");
 if(!WastePlugin.choose(Arrays.asList(waste,second),"").isEmpty())throw new AssertionError("ambiguous selection");
 if(!WastePlugin.choose(Arrays.asList(waste,second),"calendar.waste").equals("calendar.waste"))throw new AssertionError("explicit selection");
 if(!WastePlugin.choose(Arrays.asList(waste),"calendar.missing").isEmpty())throw new AssertionError("not configured");
 System.out.println("PASS: automatic, ambiguous, explicit, and missing calendar selection");
 System.out.println("PASS: sorting, German labels, date formats, timezone, duplicate filtering, next per type, past exclusion");}
}
