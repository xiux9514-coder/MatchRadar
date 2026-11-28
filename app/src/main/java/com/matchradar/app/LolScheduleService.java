package com.matchradar.app;
import android.os.Handler;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
/** Fetches the public hourly-updated LoL esports calendar feed. */
public final class LolScheduleService {
 public interface Callback { void onLoaded(List<FootballScheduleService.Match> matches,String source); void onError(String message); }
 private static final String FEED="https://hh-io.github.io/lol-esports-calendar/dist/all.ics";
 private static final ExecutorService EXEC=Executors.newSingleThreadExecutor();
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private LolScheduleService(){}
 public static void load(Callback callback){
  EXEC.execute(()->{HttpURLConnection c=null;try{
   c=(HttpURLConnection)new URL(FEED).openConnection();c.setRequestMethod("GET");c.setConnectTimeout(15000);c.setReadTimeout(20000);
   c.setRequestProperty("User-Agent","MatchRadar-Android/0.8");c.setRequestProperty("Accept","text/calendar");
   int code=c.getResponseCode();if(code<200||code>=300)throw new Exception("HTTP "+code);
   StringBuilder body=new StringBuilder();try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){String line;while((line=r.readLine())!=null)body.append(line).append("\n");}
   List<FootballScheduleService.Match> matches=parse(body.toString());if(matches.isEmpty())throw new Exception("日历源没有可解析的比赛记录");
   MAIN.post(()->callback.onLoaded(matches,"LoL Esports 日历源"));
  }catch(Exception e){MAIN.post(()->callback.onError("英雄联盟赛程暂不可用（"+e.getMessage()+"）"));}finally{if(c!=null)c.disconnect();}});
 }
 static List<FootballScheduleService.Match> parse(String raw){
  List<String> lines=new ArrayList<>();for(String line:raw.replace("\r\n","\n").replace('\r','\n').split("\n")){
   if((line.startsWith(" ")||line.startsWith("\t"))&&!lines.isEmpty()){int n=lines.size()-1;lines.set(n,lines.get(n)+line.substring(1));}else lines.add(line);
  }
  List<FootballScheduleService.Match> out=new ArrayList<>();String uid=null,start=null,summary=null,description=null;boolean inside=false;
  for(String line:lines){
   if("BEGIN:VEVENT".equals(line)){inside=true;uid=start=summary=description=null;continue;}
   if("END:VEVENT".equals(line)){
    if(inside&&start!=null&&summary!=null)try{
     long time=parseDate(start);
     String sum=unescape(summary),desc=unescape(description==null?"":description);
     String league=field(desc,"赛区:"),stage=field(desc,"阶段:"),matchup=field(desc,"对阵:");
     if(league.isEmpty()){int x=sum.indexOf(':');league=x>0?sum.substring(0,x).trim():"职业联赛";}
     String[] teams=split(matchup);if(teams[0].isEmpty()){int x=sum.indexOf(':');String rest=x>=0?sum.substring(x+1):sum;teams=split(rest.replaceAll("\\s*\\([^)]*\\)$",""));}
     if(teams[0].isEmpty())teams=new String[]{"待定",sum};
     String label="英雄联盟 · "+league+(stage.isEmpty()?"":" · "+stage);
     String status=time<System.currentTimeMillis()?"已结束/赛程记录":"未开始";
     out.add(new FootballScheduleService.Match(uid==null?"lol-"+time+"-"+out.size():uid,label,teams[0],teams[1],status,time));
    }catch(Exception ignored){}
    inside=false;continue;
   }
   if(!inside)continue;int x=line.indexOf(':');if(x<0)continue;String key=line.substring(0,x),value=line.substring(x+1);
   if(key.startsWith("UID"))uid=value;else if(key.startsWith("DTSTART"))start=value;else if(key.startsWith("SUMMARY"))summary=value;else if(key.startsWith("DESCRIPTION"))description=value;
  }
  return out;
 }
 private static long parseDate(String raw){
  String s=raw.trim();
  if(s.endsWith("Z"))return Instant.parse(s.substring(0,8)+"T"+s.substring(9,s.length()-1)+"Z").toEpochMilli();
  if(s.length()==8)return LocalDate.parse(s,DateTimeFormatter.BASIC_ISO_DATE).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
  if(s.length()==15&&s.charAt(8)=='T')return LocalDateTime.parse(s,DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss",Locale.ROOT)).toInstant(ZoneOffset.UTC).toEpochMilli();
  throw new IllegalArgumentException("不支持的 DTSTART 格式: "+s);
 }
 private static String field(String d,String key){for(String s:d.split("\\n"))if(s.startsWith(key))return s.substring(key.length()).trim();return "";}
 private static String[] split(String s){if(s==null||s.isEmpty())return new String[]{"",""};String[] p=s.split("\\s+vs\\s+",2);if(p.length!=2)p=s.split("\\s+v\\s+",2);return p.length==2?new String[]{p[0].trim(),p[1].trim()}:new String[]{"",""};}
 private static String unescape(String s){return s.replace("\\n","\n").replace("\\, ",", ").replace("\\,",",").replace("\\;",";").replace("\\\\","\\");}
}
