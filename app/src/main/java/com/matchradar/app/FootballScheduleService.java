package com.matchradar.app;

import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class FootballScheduleService {
    public interface Callback { void onLoaded(List<Match> matches, String source); void onError(String message); }
    public static final class Match {
        public final String id, league, home, away, status;
        public final long kickoff;
        Match(String id,String league,String home,String away,String status,long kickoff){this.id=id;this.league=league;this.home=home;this.away=away;this.status=status;this.kickoff=kickoff;}
        public String title(){return home+" vs "+away;}
        public String detail(){return league+" · "+status;}
    }
    private static final ExecutorService EXEC=Executors.newSingleThreadExecutor();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private FootballScheduleService(){}
    public static void load(Callback callback){
        EXEC.execute(()->{
            try {
                List<Match> all=new ArrayList<>();
                LocalDate today=LocalDate.now();
                String dates=today.format(DateTimeFormatter.BASIC_ISO_DATE)+"-"+today.plusDays(30).format(DateTimeFormatter.BASIC_ISO_DATE);
                loadLeague("eng.1","英超",dates,all);
                loadLeague("esp.1","西甲",dates,all);
                MAIN.post(()->callback.onLoaded(all,"ESPN公开赛程"));
            } catch(Exception e){MAIN.post(()->callback.onError("暂时无法获取足球赛程，请检查网络后重试"));}
        });
    }
    private static void loadLeague(String league,String label,String dates,List<Match> out)throws Exception{
        URL url=new URL("https://site.api.espn.com/apis/site/v2/sports/soccer/"+league+"/scoreboard?dates="+dates+"&limit=100");
        HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setRequestMethod("GET");c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setRequestProperty("User-Agent","MatchRadar-Android/0.3");
        try{
            int code=c.getResponseCode();if(code<200||code>=300)throw new Exception("HTTP "+code);
            java.io.InputStream in=c.getInputStream();java.io.ByteArrayOutputStream outBytes=new java.io.ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)outBytes.write(buf,0,n);
            JSONObject root=new JSONObject(outBytes.toString("UTF-8"));JSONArray events=root.optJSONArray("events");if(events==null)return;
            for(int i=0;i<events.length();i++){
                JSONObject e=events.optJSONObject(i);if(e==null)continue;JSONArray comps=e.optJSONArray("competitions");if(comps==null||comps.length()==0)continue;
                JSONObject comp=comps.optJSONObject(0);JSONArray teams=comp==null?null:comp.optJSONArray("competitors");if(teams==null||teams.length()<2)continue;
                String home="",away="";for(int j=0;j<teams.length();j++){JSONObject team=teams.optJSONObject(j);JSONObject t=team==null?null:team.optJSONObject("team");String name=t==null?"未知球队":t.optString("displayName","未知球队");if("home".equals(team.optString("homeAway")))home=name;else away=name;}
                String date=e.optString("date","");long millis=java.time.Instant.parse(date).toEpochMilli();String id=e.optString("id",league+"-"+millis);
                String status="未开始";JSONObject st=e.optJSONObject("status");if(st!=null){JSONObject type=st.optJSONObject("type");if(type!=null)status=type.optString("shortDetail",type.optString("description","未开始"));}
                out.add(new Match(id,label,home,away,status,millis));
            }
        } finally {c.disconnect();}
    }
}