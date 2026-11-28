package com.matchradar.app;

import android.Manifest;
import android.app.Activity;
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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class MainActivity extends Activity {
    private final int bg=Color.rgb(10,17,32), panel=Color.rgb(22,34,56), panel2=Color.rgb(30,47,74), white=Color.rgb(240,245,255), muted=Color.rgb(157,174,199), blue=Color.rgb(67,143,235), cyan=Color.rgb(62,190,220);
    private YearMonth month=YearMonth.now();
    private LocalDate selected=LocalDate.now();
    private String filter="全部";
    private LinearLayout root, eventList;
    private GridLayout calendar;
    private TextView monthTitle, selectedTitle;

    @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);createChannel();
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},10);
        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setBackgroundColor(bg);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(10),dp(16),dp(22));sc.addView(root);setContentView(sc);build();
    }
    private void build(){
        root.addView(text("赛事雷达",27,white,true));
        root.addView(text("MATCH RADAR   ·   LOL ESPORTS   ·   FOOTBALL",10,muted,false));
        LinearLayout monthBar=new LinearLayout(this);monthBar.setGravity(Gravity.CENTER_VERTICAL);monthBar.setPadding(0,dp(12),0,dp(8));root.addView(monthBar);
        Button prev=smallButton("‹");monthBar.addView(prev,new LinearLayout.LayoutParams(dp(48),dp(42)));
        monthTitle=text("",20,white,true);monthTitle.setGravity(Gravity.CENTER);monthBar.addView(monthTitle,new LinearLayout.LayoutParams(0,dp(44),1));
        Button next=smallButton("›");monthBar.addView(next,new LinearLayout.LayoutParams(dp(48),dp(42)));
        prev.setOnClickListener(v->{month=month.minusMonths(1);selected=month.atDay(1);renderCalendar();renderSelected();});
        next.setOnClickListener(v->{month=month.plusMonths(1);selected=month.atDay(1);renderCalendar();renderSelected();});
        String[] days={"日","一","二","三","四","五","六"};GridLayout week=new GridLayout(this);week.setColumnCount(7);root.addView(week);
        for(String d:days){TextView t=text(d,13,muted,true);t.setGravity(Gravity.CENTER);GridLayout.LayoutParams p=new GridLayout.LayoutParams();p.width=0;p.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);week.addView(t,p);}
        calendar=new GridLayout(this);calendar.setColumnCount(7);calendar.setUseDefaultMargins(false);root.addView(calendar);renderCalendar();
        TextView section=text("赛事筛选",17,white,true);section.setPadding(0,dp(18),0,dp(8));root.addView(section);
        LinearLayout filters=new LinearLayout(this);filters.setOrientation(LinearLayout.HORIZONTAL);root.addView(filters);
        String[] fs={"全部","英雄联盟","英超","皇马/巴萨"};for(String f:fs){TextView chip=text(f,12,white,true);chip.setGravity(Gravity.CENTER);chip.setPadding(dp(7),dp(9),dp(7),dp(9));chip.setBackground(round(f.equals(filter)?blue:panel2,22));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(38),1);p.setMargins(dp(2),0,dp(2),0);filters.addView(chip,p);chip.setOnClickListener(v->{filter=f;for(int i=0;i<filters.getChildCount();i++){TextView c=(TextView)filters.getChildAt(i);c.setBackground(round(c.getText().toString().equals(filter)?blue:panel2,22));}renderSelected();});}
        selectedTitle=text("",18,white,true);selectedTitle.setPadding(0,dp(20),0,dp(8));root.addView(selectedTitle);
        eventList=new LinearLayout(this);eventList.setOrientation(LinearLayout.VERTICAL);root.addView(eventList);renderSelected();
        TextView note=text("赛程数据正在接入。当前不会展示未经核实的比赛，也不会发送虚假的开赛提醒。",12,muted,false);note.setPadding(dp(2),dp(18),dp(2),0);root.addView(note);
    }
    private void renderCalendar(){monthTitle.setText(month.getYear()+"年 "+month.getMonthValue()+"月");calendar.removeAllViews();int offset=month.atDay(1).getDayOfWeek().getValue()%7;int cells=((offset+month.lengthOfMonth()+6)/7)*7;for(int i=0;i<cells;i++){int day=i-offset+1;boolean valid=day>0&&day<=month.lengthOfMonth();LinearLayout cell=new LinearLayout(this);cell.setGravity(Gravity.CENTER);cell.setOrientation(LinearLayout.VERTICAL);cell.setPadding(0,dp(7),0,dp(5));if(valid&&month.atDay(day).equals(selected))cell.setBackground(round(blue,10));else cell.setBackground(round(panel,10));if(valid){TextView n=text(String.valueOf(day),14,white,month.atDay(day).equals(LocalDate.now()));cell.addView(n);if(month.atDay(day).equals(LocalDate.now())){View dot=new View(this);dot.setBackground(round(cyan,8));LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(dp(5),dp(5));dlp.topMargin=dp(3);cell.addView(dot,dlp);}}GridLayout.LayoutParams p=new GridLayout.LayoutParams();p.width=0;p.height=dp(51);p.columnSpec=GridLayout.spec(i%7,1f);p.setMargins(dp(2),dp(2),dp(2),dp(2));calendar.addView(cell,p);if(valid){LocalDate date=month.atDay(day);cell.setOnClickListener(v->{selected=date;renderCalendar();renderSelected();});}}}
    private void renderSelected(){if(eventList==null)return;selectedTitle.setText(selected.format(DateTimeFormatter.ofPattern("M月d日 · EEEE",Locale.CHINA)));eventList.removeAllViews();LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(14),dp(14),dp(14));card.setBackground(round(panel,14));eventList.addView(card);card.addView(text("这一天还没有已验证的赛事",15,white,true));TextView desc=text("接入可靠赛程源后，这里会显示比赛双方、赛事阶段、开赛时间、直播信息和提醒状态。",12,muted,false);desc.setPadding(0,dp(7),0,0);card.addView(desc);TextView local=text("当前筛选："+filter,11,cyan,false);local.setPadding(0,dp(10),0,0);card.addView(local);}
    private Button smallButton(String s){Button b=new Button(this);b.setText(s);b.setTextColor(white);b.setTextSize(22);b.setAllCaps(false);b.setBackground(round(panel2,10));return b;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private GradientDrawable round(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel("matches","赛事提醒",NotificationManager.IMPORTANCE_HIGH);c.setDescription("比赛开始前和开赛时提醒");((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}}
}