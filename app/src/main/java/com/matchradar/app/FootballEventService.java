package com.matchradar.app;

import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Fetches soccer goal and assist events without opening an external browser. */
public final class FootballEventService {
    public static final class Event {
        public final String minute, scorer, assist, team;
        Event(String minute,String scorer,String assist,String team){this.minute=minute;this.scorer=scorer;this.assist=assist;this.team=team;}
    }
    public interface Callback {void onLoaded(List<Event> events,String message);void onError(String error);}
    private static final ExecutorService EXEC=Executors.newSingleThreadExecutor();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private FootballEventService(){}
    public static void load(String leagueCode,String gameId,Callback callback){
        if(leagueCode==null||leagueCode.isEmpty()||gameId==null||!gameId.matches("[0-9]+")){
            MAIN.post(()->callback.onError("该场比赛暂不支持事件详情"));return;
        }
        EXEC.execute(()->{
            HttpURLConnection conn=null;
            try{
                String endpoint="https://site.api.espn.com/apis/site/v2/sports/soccer/"+leagueCode+"/summary?event="+gameId;
                conn=(HttpURLConnection)new URL(endpoint).openConnection();
                conn.setConnectTimeout(12000);conn.setReadTimeout(12000);
                conn.setRequestProperty("User-Agent","MatchRadar-Android/0.9");
                if(conn.getResponseCode()!=200)throw new Exception("数据源 HTTP "+conn.getResponseCode());
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                try(InputStream in=conn.getInputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}
                JSONObject root=new JSONObject(out.toString("UTF-8"));
                List<Event> events=new ArrayList<>();Set<String> seen=new HashSet<>();
                for(String key:new String[]{"scoringPlays","keyEvents","plays","details"})readEvents(root.optJSONArray(key),events,seen);
                JSONObject header=root.optJSONObject("header");
                JSONArray competitions=header==null?null:header.optJSONArray("competitions");
                if(competitions!=null&&competitions.length()>0){
                    JSONObject competition=competitions.optJSONObject(0);
                    if(competition!=null){
                        for(String key:new String[]{"details","scoringPlays","keyEvents"})readEvents(competition.optJSONArray(key),events,seen);
                    }
                }
                java.util.Collections.sort(events,(a,b)->Integer.compare(minuteNumber(a.minute),minuteNumber(b.minute)));
                MAIN.post(()->callback.onLoaded(events,events.isEmpty()?"数据源暂未提供这场比赛的进球和助攻明细":""));
            }catch(Exception ex){
                MAIN.post(()->callback.onError("暂时无法获取进球记录，请检查网络后重试"));
            }finally{if(conn!=null)conn.disconnect();}
        });
    }
    private static int minuteNumber(String minute){
        try{return Integer.parseInt(minute.replaceAll("[^0-9].*$",""));}catch(Exception e){return 0;}
    }
    private static void readEvents(JSONArray array,List<Event> out,Set<String> seen){
        if(array==null)return;
        for(int i=0;i<array.length();i++){
            JSONObject obj=array.optJSONObject(i);if(obj==null)continue;
            JSONObject type=obj.optJSONObject("type");
            String kind=(type==null?"":type.optString("text","")+" "+type.optString("name",""))+" "+obj.optString("type","")+" "+obj.optString("text","");
            String lower=kind.toLowerCase(java.util.Locale.ROOT);
            boolean goal=obj.optBoolean("scoringPlay",false)||lower.contains("goal")||lower.contains("penalty scored");
            if(!goal||lower.contains("own goal disallowed")||lower.contains("goal disallowed"))continue;
            JSONObject clock=obj.optJSONObject("clock");
            String minute=clock==null?"":clock.optString("displayValue","");
            if(minute.isEmpty())minute=obj.optString("clock","");
            if(minute.isEmpty())minute="—";
            String scorer="",assist="";
            JSONArray athletes=obj.optJSONArray("athletes");
            if(athletes!=null)for(int j=0;j<athletes.length();j++){
                JSONObject a=athletes.optJSONObject(j);if(a==null)continue;
                JSONObject athlete=a.optJSONObject("athlete");
                String name=athlete==null?a.optString("displayName",""):athlete.optString("displayName","");
                String role=a.optString("type","").toLowerCase(java.util.Locale.ROOT);
                if(role.contains("assist"))assist=name;else if(scorer.isEmpty())scorer=name;
            }
            JSONArray participants=obj.optJSONArray("participants");
            if(participants!=null)for(int j=0;j<participants.length();j++){
                JSONObject p=participants.optJSONObject(j);if(p==null)continue;
                JSONObject athlete=p.optJSONObject("athlete");
                String name=athlete==null?p.optString("displayName",""):athlete.optString("displayName","");
                String role=p.optString("type","").toLowerCase(java.util.Locale.ROOT);
                if(role.contains("assist"))assist=name;else if(scorer.isEmpty())scorer=name;
            }
            if(scorer.isEmpty())scorer=obj.optString("shortText",obj.optString("text","进球"));
            JSONObject team=obj.optJSONObject("team");
            String teamName=team==null?"":team.optString("displayName","");
            String signature=minute+"|"+scorer+"|"+teamName;
            if(seen.add(signature))out.add(new Event(minute,scorer,assist,teamName));
        }
    }
}
