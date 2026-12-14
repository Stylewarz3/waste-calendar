package io.github.wastecalendar;
import me.jxl.kiosk.plugins.KioskPlugin;
import me.jxl.kiosk.plugins.PluginHost;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;

public final class WastePlugin implements KioskPlugin {
    private PluginHost host;
    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> polling;
    private boolean shown, seenVisibility, seenCalendars, calendarsReady, calendarsInFlight, inFlight;
    private long generation;
    private String preference = "", calendar = "";
    private List<?> calendars = Collections.emptyList(), rawEvents = Collections.emptyList();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE dd.MM.", Locale.GERMAN);
    private static final DateTimeFormatter DATE_EN = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH);

    @Override public synchronized void start(PluginHost h, Map<String,Object> settings) {
        host=h; shown=false; seenVisibility=false; seenCalendars=false; calendarsReady=false;
        inFlight=false; calendarsInFlight=false; generation++; calendar=""; preference=selected(settings);
        calendars=Collections.emptyList(); rawEvents=Collections.emptyList();
        scheduler=Executors.newSingleThreadScheduledExecutor(r -> { Thread t=new Thread(r,"waste-calendar"); t.setDaemon(true); return t; });
        publish("loading");
        h.subscribe("dashboard.cards"); h.subscribe("calendars.state");
        h.executeCommand("getCardState", Collections.emptyMap(), (ok,data,error)-> {
            synchronized(this) { if(host==h && !seenVisibility && ok) follow(number(map(data).get("shown"))>0); }
        });
        readCalendars();
    }
    private static String selected(Map<String,Object> settings) {
        Object raw=settings==null?null:settings.get("calendar"); String id=raw==null?"":raw.toString().trim();
        return id.matches("calendar\\.[a-z0-9_]+")?id:"";
    }
    static String choose(List<?> list,String preference) {
        Set<String> matches=new LinkedHashSet<>();
        for(Object value:list) {
            Map<?,?> c=map(value); Object raw=c.get("entity");
            if(!(raw instanceof String)) continue;
            String id=(String)raw; if(!id.matches("calendar\\.[a-z0-9_]+")) continue;
            if(!preference.isEmpty() && preference.equals(id)) return id;
            String n=(id+" "+String.valueOf(c.get("name"))).toLowerCase(Locale.GERMAN);
            if(n.contains("abfall")||n.contains("müll")||n.contains("muell")||n.contains("waste")||n.contains("garbage")||n.contains("entsorgung")||n.contains("refuse")||n.contains("rubbish")||n.contains("recycling")||n.contains("trash")) matches.add(id);
        }
        return preference.isEmpty() && matches.size()==1 ? matches.iterator().next() : "";
    }
    private void readCalendars() {
        final PluginHost h=host; if(h==null || calendarsInFlight) return;
        calendarsInFlight=true;
        h.executeCommand("getCalendars",Collections.emptyMap(),(ok,data,error)-> {
            synchronized(this) {
                if(host!=h) return;
                calendarsInFlight=false;
                if(seenCalendars) return;
                Object list=map(data).get("calendars");
                if(ok && list instanceof List) acceptCalendars((List<?>)list);
                else if(!calendarsReady) publish("error");
            }
        });
    }
    private void acceptCalendars(List<?> list) { calendars=list; calendarsReady=true; reselect(); }
    private void reselect() {
        if(!calendarsReady) return;
        String next=choose(calendars,preference);
        if(!next.equals(calendar)) {
            generation++; calendar=next; inFlight=false; rawEvents=Collections.emptyList();
            if(!next.isEmpty()) publish("loading");
        }
        if(calendar.isEmpty()) publish("select"); else if(shown) fetch();
    }
    @Override public synchronized void configure(Map<String,Object> settings) {
        if(host==null) return; String next=selected(settings);
        if(!next.equals(preference)) { preference=next; reselect(); }
    }
    @Override public void execute(String command, Map<String,Object> args) { }
    @Override public synchronized void onEvent(String event, Map<String,Object> payload) {
        if(host==null) return;
        if("ks.dashboard.cards".equals(event)) { seenVisibility=true; follow(number(payload.get("shown"))>0); }
        if("ks.calendars.state".equals(event) && payload.get("calendars") instanceof List) {
            seenCalendars=true; acceptCalendars((List<?>)payload.get("calendars"));
        }
    }
    private void follow(boolean visible) {
        if(visible==shown) return; shown=visible;
        if(polling!=null) { polling.cancel(false); polling=null; }
        if(visible) {
            refresh();
            polling=scheduler.scheduleWithFixedDelay(()-> { synchronized(this) { if(host!=null && shown) refresh(); } },5,5,TimeUnit.MINUTES);
        }
    }
    private void refresh() { if(!calendarsReady) readCalendars(); else fetch(); }
    private void fetch() {
        if(host==null || !shown || inFlight || !calendarsReady) return;
        if(calendar.isEmpty()) { publish("select"); return; }
        final PluginHost h=host; final long g=generation; final String id=calendar;
        final ZoneId zone=ZoneId.systemDefault(); final LocalDate today=LocalDate.now(zone);
        Map<String,Object> message=new LinkedHashMap<>();
        message.put("type","call_service"); message.put("domain","calendar"); message.put("service","get_events");
        message.put("target",Collections.singletonMap("entity_id",id));
        Map<String,Object> args=new LinkedHashMap<>();
        args.put("start_date_time",today.atStartOfDay(zone).toOffsetDateTime().toString());
        args.put("end_date_time",today.plusDays(90).atStartOfDay(zone).toOffsetDateTime().toString());
        message.put("service_data",args); message.put("return_response",true);
        inFlight=true;
        try {
            h.haCall(message,(ok,data,error)-> {
                synchronized(this) {
                    if(host!=h || generation!=g) return;
                    inFlight=false;
                    if(!ok) { publish("error"); h.log("Waste calendar request failed"); return; }
                    Object events=map(map(map(data).get("response")).get(id)).get("events");
                    if(!(events instanceof List)) { publish("error"); h.log("Waste calendar: missing events in service response"); return; }
                    rawEvents=new ArrayList<>((List<?>)events); publish("ok");
                }
            });
        } catch(RuntimeException e) { inFlight=false; publish("error"); h.log("Waste calendar request failed: "+e.getClass().getSimpleName()); }
    }
    private void publish(String status) {
        if(host==null) return;
        ZoneId zone=ZoneId.systemDefault();
        Map<String,Object> d=new LinkedHashMap<>(); d.put("calendar",calendar); d.put("status",status);
        d.put("events",normalize(rawEvents,LocalDate.now(zone),zone));
        host.publishCardData("waste",d);
    }
    @Override public synchronized void stop() {
        generation++; host=null; shown=false; inFlight=false;
        if(polling!=null) polling.cancel(false); polling=null;
        if(scheduler!=null) scheduler.shutdownNow(); scheduler=null;
        calendars=Collections.emptyList(); rawEvents=Collections.emptyList();
    }
    private static int number(Object o) {return o instanceof Number?((Number)o).intValue():0;}
    private static Map<?,?> map(Object o) {return o instanceof Map?(Map<?,?>)o:Collections.emptyMap();}
    static LocalDate day(Object raw, ZoneId zone) {
        if(raw instanceof Map) { Map<?,?> m=(Map<?,?>)raw; raw=m.containsKey("date")?m.get("date"):m.get("dateTime"); }
        if(!(raw instanceof String)) return null;
        String s=(String)raw;
        try {return LocalDate.parse(s);}catch(RuntimeException ignored){}
        try {return OffsetDateTime.parse(s).atZoneSameInstant(zone).toLocalDate();}catch(RuntimeException ignored){}
        try {return LocalDateTime.parse(s).toLocalDate();}catch(RuntimeException ignored){}
        return null;
    }
    static String kind(String label) {
        String n=label.toLowerCase(Locale.GERMAN);
        if(n.contains("gelb")||n.contains("leichtverpack")||n.contains("wertstoff")||n.contains("yellow")||n.contains("packaging")||n.contains("plastic")) return "yellow";
        if(n.equals("restmüll")||n.equals("rest")||n.contains("restabfall")||n.contains("restmüll")||n.contains("restmuell")||n.contains("resttonne")||n.contains("hausmüll")||n.contains("hausmuell")||n.contains("residual")||n.contains("general waste")||n.contains("household waste")||n.contains("black bin")) return "residual";
        if(n.contains("bio")||n.contains("kompost")||n.contains("organic")||n.contains("compost")||n.contains("food waste")) return "organic";
        if(n.contains("papier")||n.contains("pappe")||n.contains("paper")||n.contains("cardboard")) return "paper";
        return "other";
    }
    static List<Map<String,Object>> normalize(List<?> events,LocalDate today,ZoneId zone) {
        List<Map<String,Object>> out=new ArrayList<>(); Set<String> seen=new HashSet<>();
        for(Object event:events) {
            Map<?,?> m=map(event); LocalDate day=day(m.get("start"),zone); Object title=m.get("summary");
            if(day==null||day.isBefore(today)||!day.isBefore(today.plusDays(90))||!(title instanceof String)) continue;
            String raw=((String)title).trim(); if(raw.isEmpty()) continue;
            if(raw.length()>80) raw=raw.substring(0,80);
            String k=kind(raw); String label=raw, labelEn=raw;
            switch(k) {case "yellow":label="Gelbe Tonne";labelEn="Packaging waste";break;case "residual":label="Restmüll";labelEn="Residual waste";break;case "organic":label="Biotonne";labelEn="Organic waste";break;case "paper":label="Altpapier";labelEn="Paper waste";break;default:break;}
            String group=k.equals("other")?"other:"+raw.toLowerCase(Locale.GERMAN):k;
            if(!seen.add(day.toString()+"|"+group)) continue;
            long days=ChronoUnit.DAYS.between(today,day);
            Map<String,Object> row=new LinkedHashMap<>();row.put("day",day.toString());row.put("date",DATE.format(day));row.put("days",days);row.put("relative",days==0?"Heute":days==1?"Morgen":"in "+days+" Tagen");row.put("kind",k);row.put("group",group);row.put("label",label);row.put("label_en",labelEn);row.put("date_en",DATE_EN.format(day));row.put("relative_en",days==0?"Today":days==1?"Tomorrow":"in "+days+" days");out.add(row);
        }
        out.sort(Comparator.comparing(o->(String)o.get("day")));
        Set<String> types=new HashSet<>(); for(Map<String,Object> row:out) row.put("first",types.add((String)row.get("group")));
        // Bound publication size: keep earliest 24 plus first entries of later types (max 12 more).
        if(out.size()>24) { List<Map<String,Object>> limited=new ArrayList<>(out.subList(0,24)); for(int i=24;i<out.size() && limited.size()<36;i++) if(Boolean.TRUE.equals(out.get(i).get("first"))) limited.add(out.get(i)); out=limited; }
        return out;
    }
}
