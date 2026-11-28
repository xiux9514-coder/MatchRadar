package com.matchradar.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.time.Instant;
import java.time.ZoneId;

public class MainActivity extends Activity {
    private final int bg=Color.rgb(8,15,29), surface=Color.rgb(17,29,49), tile=Color.rgb(23,39,64), tileAlt=Color.rgb(27,45,72), white=Color.rgb(239,245,255), muted=Color.rgb(143,161,188), blue=Color.rgb(59,139,239), cyan=Color.rgb(64,198,218), line=Color.rgb(38,56,82);
    private YearMonth month=YearMonth.now();
    private LocalDate weekStart=LocalDate.now().minusDays(LocalDate.now().getDayOfWeek().getValue()-1);
    private LocalDate selected=LocalDate.now();
    private String filter="全部";
    private LinearLayout root, eventList, filters;
    private GridLayout calendar;
    private TextView monthTitle, monthCaption, selectedTitle;
    private final List<FootballScheduleService.Match> footballMatches=new ArrayList<>();
    private TextView dataStatus;
    private TextView refreshButton;
    private boolean refreshInProgress=false;
    private final android.os.Handler liveHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable liveTick=new Runnable(){@Override public void run(){boolean live=false;for(FootballScheduleService.Match m:footballMatches)if("in".equals(m.state)){live=true;break;}if(live&&!refreshInProgress)refreshAll();liveHandler.postDelayed(this,60000);}};
    private int refreshTasks=0;
    private String footballStatus="足球赛程待同步", lolStatus="英雄联盟赛程待同步";
    private String lastRefreshText="尚未刷新";

    @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);getWindow().getDecorView().setSystemUiVisibility(0);createChannel();
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},10);
        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setBackgroundColor(bg);sc.setClipToPadding(false);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(14),dp(18),dp(28));sc.addView(root);setContentView(sc);build();
    }
    @Override protected void onResume(){super.onResume();liveHandler.removeCallbacks(liveTick);liveHandler.postDelayed(liveTick,60000);}
    @Override protected void onPause(){liveHandler.removeCallbacks(liveTick);super.onPause();}
    private void build(){
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);root.addView(header);
        LinearLayout brandBlock=new LinearLayout(this);brandBlock.setOrientation(LinearLayout.VERTICAL);header.addView(brandBlock,new LinearLayout.LayoutParams(0,-2,1));
        TextView brand=text("赛事雷达",29,white,true);brandBlock.addView(brand);
        TextView sub=text("MATCH RADAR   ·   LOL ESPORTS   ·   FOOTBALL",10,muted,false);sub.setLetterSpacing(.07f);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(3);brandBlock.addView(sub,sp);
        ImageView mascot=new ImageView(this);mascot.setImageResource(R.drawable.shiroha_avatar_fixed);mascot.setBackground(round(tile,18));mascot.setPadding(dp(3),dp(3),dp(3),dp(3));mascot.setScaleType(ImageView.ScaleType.FIT_CENTER);mascot.setAdjustViewBounds(true);mascot.setVisibility(View.VISIBLE);mascot.setMinimumWidth(dp(76));mascot.setMinimumHeight(dp(82));mascot.setContentDescription("鸣濑白羽，点击互动");LinearLayout.LayoutParams mascotParams=new LinearLayout.LayoutParams(dp(76),dp(82));mascotParams.leftMargin=dp(8);header.addView(mascot,mascotParams);
        mascot.setOnClickListener(v->new android.app.AlertDialog.Builder(MainActivity.this).setMessage("烦色特！").setPositiveButton("好吧", (dialog,which)->dialog.dismiss()).show());
        LinearLayout monthBar=new LinearLayout(this);monthBar.setGravity(Gravity.CENTER_VERTICAL);monthBar.setPadding(0,dp(12),0,dp(8));root.addView(monthBar);
        Button prev=navButton("‹");monthBar.addView(prev,new LinearLayout.LayoutParams(dp(40),dp(40)));
        LinearLayout monthNames=new LinearLayout(this);monthNames.setOrientation(LinearLayout.VERTICAL);monthNames.setGravity(Gravity.CENTER);monthBar.addView(monthNames,new LinearLayout.LayoutParams(0,-2,1));
        monthTitle=text("",20,white,true);monthTitle.setGravity(Gravity.CENTER);monthNames.addView(monthTitle);
        monthCaption=text("赛事日历 · 本地时间",9,muted,false);monthCaption.setGravity(Gravity.CENTER);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(2);monthNames.addView(monthCaption,cp);
        Button next=navButton("›");monthBar.addView(next,new LinearLayout.LayoutParams(dp(40),dp(40)));
        prev.setOnClickListener(v->changeWeek(-1));next.setOnClickListener(v->changeWeek(1));
        LinearLayout calendarCard=new LinearLayout(this);calendarCard.setOrientation(LinearLayout.VERTICAL);calendarCard.setPadding(dp(8),dp(7),dp(8),dp(7));calendarCard.setBackground(round(surface,18));root.addView(calendarCard);
        GridLayout week=new GridLayout(this);week.setColumnCount(7);calendarCard.addView(week);
        String[] days={"一","二","三","四","五","六","日"};for(String d:days){TextView t=text(d,11,muted,true);t.setGravity(Gravity.CENTER);GridLayout.LayoutParams p=new GridLayout.LayoutParams();p.width=0;p.height=dp(23);p.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);week.addView(t,p);}
        calendar=new GridLayout(this);calendar.setColumnCount(7);calendar.setUseDefaultMargins(false);calendarCard.addView(calendar);renderCalendar();
        calendarCard.setOnTouchListener(new View.OnTouchListener(){float downX,downY;@Override public boolean onTouch(View v,android.view.MotionEvent e){if(e.getAction()==android.view.MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();return true;}if(e.getAction()==android.view.MotionEvent.ACTION_UP){float dx=e.getX()-downX,dy=e.getY()-downY;if(Math.abs(dx)>dp(48)&&Math.abs(dx)>Math.abs(dy)*1.3f){changeWeek(dx<0?1:-1);return true;}return false;}return true;}});
        LinearLayout legend=new LinearLayout(this);legend.setGravity(Gravity.CENTER_VERTICAL);legend.setPadding(dp(4),dp(6),dp(4),dp(1));calendarCard.addView(legend);
        View todayDot=new View(this);todayDot.setBackground(round(cyan,8));legend.addView(todayDot,new LinearLayout.LayoutParams(dp(5),dp(5)));TextView todayLabel=text("今天",9,muted,false);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-2,-2);tl.leftMargin=dp(5);legend.addView(todayLabel,tl);
        TextView selectedLabel=text("蓝色为当前选中日期",9,muted,false);selectedLabel.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);legend.addView(selectedLabel,new LinearLayout.LayoutParams(0,dp(16),1));
        TextView section=text("赛事分类",17,white,true);section.setPadding(0,dp(17),0,dp(8));root.addView(section);
        filters=new LinearLayout(this);filters.setOrientation(LinearLayout.HORIZONTAL);root.addView(filters);
        String[] fs={"全部","英雄联盟","英超","皇马/巴萨","欧冠"};for(String f:fs){TextView chip=text(f,12,white,true);chip.setGravity(Gravity.CENTER);chip.setPadding(dp(5),dp(10),dp(5),dp(10));chip.setBackground(round(f.equals(filter)?blue:tileAlt,24));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(42),1);p.setMargins(dp(2),0,dp(2),0);filters.addView(chip,p);chip.setOnClickListener(v->{filter=f;refreshFilters();renderSelected();});}
        refreshButton=text("↻  刷新赛程",13,white,true);refreshButton.setGravity(Gravity.CENTER);refreshButton.setPadding(0,dp(13),0,dp(13));refreshButton.setBackground(round(tileAlt,13));LinearLayout.LayoutParams refreshParams=new LinearLayout.LayoutParams(-1,-2);refreshParams.topMargin=dp(12);root.addView(refreshButton,refreshParams);refreshButton.setOnClickListener(v->refreshAll());
        TextView reminderAccess=text("开启精准赛事提醒权限  ›",13,cyan,true);reminderAccess.setGravity(Gravity.CENTER);reminderAccess.setPadding(0,dp(13),0,dp(13));reminderAccess.setBackground(round(surface,13));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.topMargin=dp(12);root.addView(reminderAccess,rp);reminderAccess.setOnClickListener(v->{if(Build.VERSION.SDK_INT>=31){AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);if(!am.canScheduleExactAlarms()){Intent intent=new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:"+getPackageName()));startActivity(intent);}else{android.widget.Toast.makeText(this,"精准提醒权限已开启，等待赛事数据接入后即可安排提醒",android.widget.Toast.LENGTH_LONG).show();}}else{android.widget.Toast.makeText(this,"当前系统支持精准提醒",android.widget.Toast.LENGTH_SHORT).show();}});
        selectedTitle=text("",18,white,true);selectedTitle.setPadding(0,dp(20),0,dp(10));root.addView(selectedTitle);
        eventList=new LinearLayout(this);eventList.setOrientation(LinearLayout.VERTICAL);root.addView(eventList);renderSelected();
        dataStatus=text("正在同步赛事…",11,muted,false);dataStatus.setGravity(Gravity.CENTER);dataStatus.setPadding(0,dp(14),0,0);root.addView(dataStatus);
        refreshAll();
    }
    private void changeWeek(int amount){
        weekStart=weekStart.plusWeeks(amount);selected=weekStart.plusDays(Math.min(6,selected.getDayOfWeek().getValue()-1));
        month=YearMonth.from(selected);renderCalendar();renderSelected();
    }
    private void renderCalendar(){
        LocalDate weekEnd=weekStart.plusDays(6);
        monthTitle.setText(weekStart.getMonthValue()==weekEnd.getMonthValue()?
            weekStart.getYear()+"年 "+weekStart.getMonthValue()+"月":
            weekStart.getMonthValue()+"月 / "+weekEnd.getMonthValue()+"月");
        monthCaption.setText(weekStart.format(DateTimeFormatter.ofPattern("M月d日"))+" — "+weekEnd.format(DateTimeFormatter.ofPattern("M月d日"))+"  ·  左右滑动切换周");
        calendar.removeAllViews();
        for(int i=0;i<7;i++){
            LocalDate date=weekStart.plusDays(i);
            boolean isSelected=date.equals(selected),isToday=date.equals(LocalDate.now());
            LinearLayout cell=new LinearLayout(this);cell.setGravity(Gravity.CENTER);cell.setOrientation(LinearLayout.VERTICAL);
            cell.setPadding(dp(1),dp(5),dp(1),dp(4));cell.setBackground(round(isSelected?blue:tile,10));
            TextView n=text(String.valueOf(date.getDayOfMonth()),17,isSelected?Color.WHITE:white,isSelected||isToday);
            n.setGravity(Gravity.CENTER);cell.addView(n);
            View marker=new View(this);marker.setBackground(round(hasMatchOn(date)?cyan:(isToday?Color.rgb(52,190,205):(isSelected?Color.WHITE:tile)),8));
            LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(dp(5),dp(5));mp.topMargin=dp(5);cell.addView(marker,mp);
            cell.setOnTouchListener(new View.OnTouchListener(){float x,y;@Override public boolean onTouch(View v,android.view.MotionEvent e){if(e.getAction()==android.view.MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();return true;}if(e.getAction()==android.view.MotionEvent.ACTION_UP){float dx=e.getRawX()-x,dy=e.getRawY()-y;if(Math.abs(dx)>dp(38)&&Math.abs(dx)>Math.abs(dy)){changeWeek(dx<0?1:-1);}else if(Math.abs(dx)<dp(15)&&Math.abs(dy)<dp(15)){selected=date;month=YearMonth.from(date);renderCalendar();renderSelected();}return true;}return true;}});
            GridLayout.LayoutParams p=new GridLayout.LayoutParams();p.width=0;p.height=dp(56);
            p.columnSpec=GridLayout.spec(i,1f);p.setMargins(dp(1),dp(1),dp(1),dp(1));calendar.addView(cell,p);
        }
    }
    private void refreshFilters(){for(int i=0;i<filters.getChildCount();i++){TextView c=(TextView)filters.getChildAt(i);c.setBackground(round(c.getText().toString().equals(filter)?blue:tileAlt,24));}}
    private void renderSelected(){if(eventList==null)return;selectedTitle.setText(selected.format(DateTimeFormatter.ofPattern("M月d日 · EEEE",Locale.CHINA)));eventList.removeAllViews();
        int count=0; for(FootballScheduleService.Match match:footballMatches){LocalDate matchDate=Instant.ofEpochMilli(match.kickoff).atZone(ZoneId.systemDefault()).toLocalDate();if(!matchDate.equals(selected))continue;if(!("全部".equals(filter)||("英雄联盟".equals(filter)&&match.league.startsWith("英雄联盟"))||("英超".equals(filter)&&"英超".equals(match.league))||("皇马/巴萨".equals(filter)&&"西甲".equals(match.league))||("欧冠".equals(filter)&&"欧冠".equals(match.league))))continue; addMatchCard(match);count++;}
        if(count>0)return; List<FootballScheduleService.Match> upcoming=new ArrayList<>();long now=System.currentTimeMillis();for(FootballScheduleService.Match m:footballMatches)if(m.kickoff>=now && ("全部".equals(filter)||("英雄联盟".equals(filter)&&m.league.startsWith("英雄联盟"))||("英超".equals(filter)&&"英超".equals(m.league))||("皇马/巴萨".equals(filter)&&"西甲".equals(m.league))||("欧冠".equals(filter)&&"欧冠".equals(m.league))))upcoming.add(m);java.util.Collections.sort(upcoming,(a,b)->Long.compare(a.kickoff,b.kickoff));if(!upcoming.isEmpty()){TextView upcomingTitle=text("接下来关注的比赛",13,muted,true);upcomingTitle.setPadding(0,dp(2),0,dp(9));eventList.addView(upcomingTitle);for(int i=0;i<Math.min(5,upcoming.size());i++)addMatchCard(upcoming.get(i));return;}
        if("英雄联盟".equals(filter)){List<FootballScheduleService.Match> recent=new ArrayList<>();for(FootballScheduleService.Match m:footballMatches)if(m.league.startsWith("英雄联盟"))recent.add(m);java.util.Collections.sort(recent,(a,b)->Long.compare(b.kickoff,a.kickoff));if(!recent.isEmpty()){TextView recentTitle=text("近期英雄联盟赛程记录",13,muted,true);recentTitle.setPadding(0,dp(2),0,dp(9));eventList.addView(recentTitle);for(int i=0;i<Math.min(8,recent.size());i++)addMatchCard(recent.get(i));TextView note=text("当前数据源尚未发布更晚的未来场次；新赛程公布后可点击刷新同步。",11,muted,false);note.setPadding(0,dp(6),0,0);eventList.addView(note);return;}}
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(16),dp(16),dp(16),dp(16));card.setBackground(round(surface,18));eventList.addView(card);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);card.addView(row);
        TextView mark=text("—",19,cyan,true);row.addView(mark);TextView heading=text("暂无已确认赛事",15,white,true);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(0,-2,1);hp.leftMargin=dp(8);row.addView(heading,hp);
        TextView desc=text("接入可靠赛程源后，这里会显示比赛双方、赛事阶段、开赛时间、直播信息和提醒状态。",12,muted,false);desc.setLineSpacing(dp(3),1f);desc.setPadding(0,dp(9),0,0);card.addView(desc);
        TextView local=text("当前分类："+filter,11,cyan,false);local.setPadding(0,dp(12),0,0);card.addView(local);
    }
    private void refreshAll(){
        if(refreshInProgress){android.widget.Toast.makeText(this,"正在刷新，请稍候",android.widget.Toast.LENGTH_SHORT).show();return;}
        refreshInProgress=true;refreshTasks=2;
        if(refreshButton!=null){refreshButton.setText("⟳  正在刷新…");refreshButton.setAlpha(.65f);}
        footballStatus="正在同步英超/西甲/欧冠…";lolStatus="正在同步英雄联盟…";updateDataStatus();
        loadFootballData();loadLolSchedule();
    }
    private void updateDataStatus(){if(dataStatus!=null)dataStatus.setText(footballStatus+"  ·  "+lolStatus+"\n"+lastRefreshText);}
    private void finishRefreshTask(){
        refreshTasks--;
        if(refreshTasks<=0){
            refreshInProgress=false;lastRefreshText="最近刷新："+java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            if(refreshButton!=null){refreshButton.setText("↻  刷新赛程");refreshButton.setAlpha(1f);}
            updateDataStatus();renderSelected();renderCalendar();
        }else updateDataStatus();
    }
    private void loadFootballData(){
        FootballScheduleService.load(new FootballScheduleService.Callback(){
            public void onLoaded(List<FootballScheduleService.Match> matches,String source){
                footballMatches.removeIf(m->!m.league.startsWith("英雄联盟"));int added=0;
                for(FootballScheduleService.Match m:matches)if(isTargetClub(m)){
                    footballMatches.add(m);added++;
                    if(m.kickoff>=System.currentTimeMillis())MatchReminderScheduler.schedule(MainActivity.this,m.id,m.title(),m.detail(),m.kickoff);
                }
                footballStatus=source+" · 关注球队 "+added+" 场";finishRefreshTask();
            }
            public void onError(String message){footballStatus=message;finishRefreshTask();}
        });
    }
    private void loadLolSchedule(){
        LolScheduleService.load(new LolScheduleService.Callback(){
            public void onLoaded(List<FootballScheduleService.Match> matches,String source){
                footballMatches.removeIf(m->m.league.startsWith("英雄联盟"));footballMatches.addAll(matches);
                for(FootballScheduleService.Match m:matches)if(m.kickoff>=System.currentTimeMillis())MatchReminderScheduler.schedule(MainActivity.this,m.id,m.title(),m.detail(),m.kickoff);
                lolStatus=source+" · "+matches.size()+" 场";finishRefreshTask();
            }
            public void onError(String message){lolStatus=message;finishRefreshTask();}
        });
    }
    private boolean hasMatchOn(LocalDate date){for(FootballScheduleService.Match m:footballMatches)if(Instant.ofEpochMilli(m.kickoff).atZone(ZoneId.systemDefault()).toLocalDate().equals(date))return true;return false;}
    private boolean isTargetClub(FootballScheduleService.Match m){String all=(m.home+" "+m.away).toLowerCase(Locale.ROOT);String[] bigSix={"arsenal","chelsea","liverpool","manchester city","man city","manchester united","man united","tottenham","spurs"};boolean big=false;for(String club:bigSix)if(all.contains(club)){big=true;break;}boolean spanish=all.contains("real madrid")||all.contains("barcelona");if("英超".equals(m.league))return big;if("西甲".equals(m.league))return spanish;if("欧冠".equals(m.league))return big||spanish;return false;}
    private void addMatchCard(FootballScheduleService.Match m){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15),dp(13),dp(15),dp(13));card.setBackground(round(surface,16));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(9);eventList.addView(card,cp);
        boolean football=!m.league.startsWith("英雄联盟");
        String stateLabel="in".equals(m.state)?"● 直播中":"post".equals(m.state)?"已结束":m.status;
        if("in".equals(m.state)){card.setBackground(round(Color.rgb(20,53,62),16));View liveStripe=new View(this);liveStripe.setBackground(round(Color.rgb(74,230,170),3));LinearLayout.LayoutParams stripe=new LinearLayout.LayoutParams(-1,dp(3));stripe.bottomMargin=dp(9);card.addView(liveStripe,stripe);}
        TextView league=text(m.league+"  ·  "+stateLabel,11,"in".equals(m.state)?Color.rgb(88,221,160):cyan,true);card.addView(league);
        if(football){
            LinearLayout scoreRow=new LinearLayout(this);scoreRow.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams sr=new LinearLayout.LayoutParams(-1,-2);sr.topMargin=dp(10);sr.bottomMargin=dp(9);card.addView(scoreRow,sr);
            TextView home=text(m.home,13,white,true);home.setGravity(Gravity.CENTER);scoreRow.addView(home,new LinearLayout.LayoutParams(0,-2,1));
            boolean hasScore=!("pre".equals(m.state))&&!m.homeScore.isEmpty()&&!m.awayScore.isEmpty();
            TextView score=text(hasScore?m.homeScore+" : "+m.awayScore:"VS",hasScore?22:16,hasScore?Color.WHITE:muted,true);
            score.setGravity(Gravity.CENTER);score.setMinWidth(dp(86));if("in".equals(m.state))score.setTextColor(Color.rgb(95,239,175));scoreRow.addView(score,new LinearLayout.LayoutParams(dp(90),-2));
            TextView away=text(m.away,13,white,true);away.setGravity(Gravity.CENTER);scoreRow.addView(away,new LinearLayout.LayoutParams(0,-2,1));
        }else{
            TextView teams=text(m.title(),15,white,true);teams.setPadding(0,dp(7),0,dp(6));card.addView(teams);
        }
        String time=DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(m.kickoff));
        card.addView(text("本地开赛时间  "+time,12,muted,false));
        if(football){
            TextView info=text("点击展开进球 / 助攻记录  ▾",12,cyan,true);
            info.setPadding(0,dp(10),0,dp(4));card.addView(info);
            LinearLayout details=new LinearLayout(this);details.setOrientation(LinearLayout.VERTICAL);
            details.setVisibility(View.GONE);card.addView(details);
            final boolean[] loaded={false};
            card.setOnClickListener(v->{
                if(details.getVisibility()==View.VISIBLE){details.setVisibility(View.GONE);info.setText("点击展开进球 / 助攻记录  ▾");return;}
                details.setVisibility(View.VISIBLE);info.setText("收起比赛记录  ▴");
                if(loaded[0])return;
                details.removeAllViews();
                TextView waiting=text("正在获取比赛事件…",12,muted,false);waiting.setPadding(0,dp(12),0,dp(4));details.addView(waiting);
                FootballEventService.load(m.leagueCode,m.id,new FootballEventService.Callback(){
                    @Override public void onLoaded(java.util.List<FootballEventService.Event> events,String message){
                        if(isFinishing()||isDestroyed())return;
                        details.removeAllViews();loaded[0]=true;
                        if(events.isEmpty()){TextView empty=text(message,12,muted,false);empty.setPadding(0,dp(12),0,dp(4));details.addView(empty);return;}
                        for(FootballEventService.Event e:events){
                            LinearLayout eventRow=new LinearLayout(MainActivity.this);eventRow.setOrientation(LinearLayout.VERTICAL);
                            eventRow.setPadding(dp(9),dp(10),dp(9),dp(10));
                            LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,-2);ep.topMargin=dp(5);details.addView(eventRow,ep);
                            eventRow.setBackground(round(tileAlt,10));
                            eventRow.addView(text(e.minute+"  ⚽  "+e.scorer,13,white,true));
                            if(!e.assist.isEmpty())eventRow.addView(text("助攻："+e.assist,11,cyan,false));
                            if(!e.team.isEmpty())eventRow.addView(text(e.team,10,muted,false));
                        }
                    }
                    @Override public void onError(String error){
                        if(isFinishing()||isDestroyed())return;
                        details.removeAllViews();
                        TextView fail=text(error+"  ·  点击收起后可重新展开重试",12,muted,false);
                        fail.setPadding(0,dp(12),0,dp(4));details.addView(fail);
                    }
                });
            });
        }
    }
    private Button navButton(String s){Button b=new Button(this);b.setText(s);b.setTextColor(white);b.setTextSize(25);b.setPadding(0,0,0,dp(3));b.setAllCaps(false);b.setMinWidth(0);b.setMinimumWidth(0);b.setBackground(round(tileAlt,14));return b;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private GradientDrawable round(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel("matches","赛事提醒",NotificationManager.IMPORTANCE_HIGH);c.setDescription("比赛开始前和开赛时提醒");((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}}
}
