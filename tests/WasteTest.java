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
 if(!rows.get(1).get("label").equals("Restabfallbehälter")||!rows.get(3).get("label").equals("Papierbehälter"))throw new AssertionError("Original calendar titles");
 List<Map<String,Object>> foreign=WastePlugin.normalize(Arrays.asList(event(today.toString(),"Food waste"),event(today.toString(),"Déchets verts")),today,zone);
 if(foreign.size()!=2||!foreign.get(0).get("label").equals("Food waste")||!foreign.get(1).get("label").equals("Déchets verts"))throw new AssertionError("Original foreign-language titles");
 if(!WastePlugin.kind("General waste").equals("residual")||!WastePlugin.kind("Food waste").equals("organic")||!WastePlugin.kind("Plastic packaging").equals("yellow")||!WastePlugin.kind("Cardboard").equals("paper")||!WastePlugin.kind("Forest collection").equals("other"))throw new AssertionError("classification");
 if(!WastePlugin.normalize(Arrays.asList(event(today.plusDays(90).toString(),"Paper waste")),today,zone).isEmpty())throw new AssertionError("date horizon");
 List<Object> many=new ArrayList<>();for(int i=0;i<60;i++)many.add(event(today.plusDays(i).toString(),"Paper waste"));many.add(event(today.plusDays(80).toString(),"Organic waste"));
 List<Map<String,Object>> limited=WastePlugin.normalize(many,today,zone);
 if(limited.size()!=25||!limited.get(24).get("kind").equals("organic")||!Boolean.TRUE.equals(limited.get(24).get("first")))throw new AssertionError("bounded data preserves next type");
 System.out.println("PASS: original calendar titles, classification, date horizon and bounded publication");
 System.out.println("PASS: automatic, ambiguous, explicit, and missing calendar selection");
 System.out.println("PASS: sorting, German labels, date formats, timezone, duplicate filtering, next per type, past exclusion");}
}
