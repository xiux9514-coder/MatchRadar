package com.matchradar.app;

import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.ZoneOffset;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class FootballScheduleService {
    public interface Callback { void onLoaded(List<Match> matches, String source); void onError(String message); }
    public static final class Match {
        public final String id, league, home, away, status;
        public final long kickoff;
        public final String homeScore, awayScore, state, leagueCode;
        Match(String id,String league,String home,String away,String status,long kickoff){this(id,league,home,away,status,kickoff,"","","pre","");}
        Match(String id,String league,String home,String away,String status,long kickoff,String homeScore,String awayScore,String state,String leagueCode){this.id=id;this.league=league;this.home=home;this.away=away;this.status=status;this.kickoff=kickoff;this.homeScore=homeScore;this.awayScore=awayScore;this.state=state;this.leagueCode=leagueCode;}
        public String title(){return home+" vs "+away;}
        public String detail(){return league+" · "+status;}
    }
    private static final ExecutorService EXEC=Executors.newSingleThreadExecutor();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private FootballScheduleService(){}
    public static void load(Callback callback){
        EXEC.execute(()->{
            List<Match> all=new ArrayList<>(); List<String> errors=new ArrayList<>();
            YearMonth first=YearMonth.now(ZoneId.systemDefault());
            YearMonth second=first.plusMonths(1);
            YearMonth previous=first.minusMonths(1);
            for(String[] league:new String[][]{{"eng.1","英超"},{"esp.1","西甲"},{"uefa.champions","欧冠"}}){
                for(YearMonth month:new YearMonth[]{previous,first,second}){
                    try { loadLeague(league[0],league[1],month.format(DateTimeFormatter.ofPattern("yyyyMM")),all); }
                    catch(Exception e){errors.add(league[1]+" "+month+": "+e.getClass().getSimpleName());}
                }
            }
            Set<String> ids=new HashSet<>();List<Match> unique=new ArrayList<>();
            for(Match m:all)if(ids.add(m.leagueCode+":"+m.id))unique.add(m);
            if(unique.isEmpty()&&!errors.isEmpty())MAIN.post(()->callback.onError("赛程源暂时不可用（"+String.join("、",errors)+"），请稍后重试"));
            else {String msg="ESPN赛程 · 原始 "+unique.size()+" 场";if(!errors.isEmpty())msg+=" · 部分赛程源暂不可用";final String finalMsg=msg;List<Match> result=unique;MAIN.post(()->callback.onLoaded(result,finalMsg));}
        });
    }
    private static long parseKickoff(String value) {
        String v=value.trim();
        try { return java.time.Instant.parse(v).toEpochMilli(); } catch(Exception ignored) {}
        try { return OffsetDateTime.parse(v, DateTimeFormatter.ISO_DATE_TIME).toInstant().toEpochMilli(); } catch(Exception ignored) {}
        try { return ZonedDateTime.parse(v, DateTimeFormatter.ISO_DATE_TIME).toInstant().toEpochMilli(); } catch(Exception ignored) {}
        try { return LocalDateTime.parse(v, DateTimeFormatter.ISO_DATE_TIME).toInstant(ZoneOffset.UTC).toEpochMilli(); } catch(Exception ignored) {}
        try { return LocalDate.parse(v, DateTimeFormatter.ISO_DATE).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(); } catch(Exception ignored) {}
        throw new IllegalArgumentException("Unsupported ESPN date: "+v);
    }

    private static void loadLeague(String league,String label,String month,List<Match> out)throws Exception{
        URL url=new URL("https://site.api.espn.com/apis/site/v2/sports/soccer/"+league+"/scoreboard?dates="+month+"&limit=500");
        HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setRequestMethod("GET");c.setConnectTimeout(15000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","MatchRadar-Android/0.4");
        try{
            int code=c.getResponseCode();if(code<200||code>=300)throw new Exception("HTTP "+code);
            java.io.InputStream in=c.getInputStream();java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)bytes.write(buf,0,n);
            JSONObject root=new JSONObject(bytes.toString("UTF-8"));JSONArray events=root.optJSONArray("events");if(events==null)return;
            for(int i=0;i<events.length();i++){
                JSONObject e=events.optJSONObject(i);if(e==null)continue;JSONArray comps=e.optJSONArray("competitions");if(comps==null||comps.length()==0)continue;
                JSONObject comp=comps.optJSONObject(0);JSONArray teams=comp==null?null:comp.optJSONArray("competitors");if(teams==null||teams.length()<2)continue;
                String home="",away="",homeScore="",awayScore="";for(int j=0;j<teams.length();j++){JSONObject team=teams.optJSONObject(j);if(team==null)continue;JSONObject t=team.optJSONObject("team");String name=t==null?"未知球队":t.optString("displayName","未知球队");if("home".equals(team.optString("homeAway"))){home=name;homeScore=team.optString("score","");}else if("away".equals(team.optString("homeAway"))){away=name;awayScore=team.optString("score","");}}
                String date=e.optString("date","");if(date.isEmpty())continue;long millis;try{millis=parseKickoff(date);}catch(Exception badDate){continue;}String id=e.optString("id",league+"-"+millis);
                String status="未开始",state="pre";JSONObject st=e.optJSONObject("status");if(st!=null){JSONObject type=st.optJSONObject("type");if(type!=null){status=type.optString("shortDetail",type.optString("description","未开始"));state=type.optString("state","pre");}}
                out.add(new Match(id,label,home,away,status,millis,homeScore,awayScore,state,league));
            }
        } finally {c.disconnect();}
    }
}