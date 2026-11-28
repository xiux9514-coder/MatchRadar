package com.matchradar.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** A tiny original chibi mascot inspired by Shiroha's silver-haired, blue-accented look. */
public final class ShirohaMascotView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    public ShirohaMascotView(Context context) { super(context); setLayerType(View.LAYER_TYPE_SOFTWARE, null); setContentDescription("鸣濑白羽 Q版头像，点击查看"); }
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private void fill(Canvas c,int color) { p.setColor(color); p.setStyle(Paint.Style.FILL); p.setStrokeWidth(dp(1)); }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.save(); canvas.scale(getWidth()/dp(80f),getHeight()/dp(88f));
        // soft halo
        fill(canvas,0x223E9FEF); canvas.drawCircle(40,43,36,p);
        // hair silhouette
        fill(canvas,0xFFE9F3FF); canvas.drawOval(new RectF(12,7,68,72),p);
        Path locks=new Path(); locks.moveTo(17,31);locks.quadTo(3,43,13,63);locks.quadTo(20,57,22,48);locks.lineTo(26,72);locks.quadTo(40,80,54,71);locks.lineTo(59,48);locks.quadTo(66,62,70,62);locks.quadTo(78,37,63,23);locks.close();canvas.drawPath(locks,p);
        // face
        fill(canvas,0xFFFFE8E8); canvas.drawOval(new RectF(20,20,60,61),p);
        // bangs
        fill(canvas,0xFFF8FCFF); Path bangs=new Path();bangs.moveTo(15,34);bangs.quadTo(12,5,41,9);bangs.quadTo(67,7,66,35);bangs.quadTo(54,27,48,19);bangs.quadTo(42,34,37,38);bangs.quadTo(34,28,30,24);bangs.quadTo(25,34,15,34);canvas.drawPath(bangs,p);
        // eyes
        fill(canvas,0xFF647DB5);canvas.drawOval(new RectF(27,39,34,49),p);canvas.drawOval(new RectF(46,39,53,49),p);
        fill(canvas,Color.WHITE);canvas.drawCircle(30,41,1.5f,p);canvas.drawCircle(49,41,1.5f,p);
        // blush and mouth
        fill(canvas,0xFFFFA9B8);canvas.drawOval(new RectF(22,49,29,52),p);canvas.drawOval(new RectF(51,49,58,52),p);
        p.setColor(0xFF9B6178);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);canvas.drawArc(new RectF(37,48,44,55),15,150,false,p);p.setStyle(Paint.Style.FILL);
        // blue ribbon on right
        fill(canvas,0xFF6FA9E8);Path bow=new Path();bow.moveTo(58,15);bow.lineTo(69,9);bow.lineTo(67,23);bow.close();canvas.drawPath(bow,p);bow.reset();bow.moveTo(58,15);bow.lineTo(70,27);bow.lineTo(57,28);bow.close();canvas.drawPath(bow,p);canvas.drawCircle(59,20,3,p);
        // tiny shoulders / sailor collar
        fill(canvas,0xFFB8D9F8);canvas.drawRoundRect(new RectF(23,65,57,87),new RectF(8,8,8,8),p);
        fill(canvas,0xFFFFFFFF);Path collar=new Path();collar.moveTo(31,65);collar.lineTo(40,77);collar.lineTo(49,65);collar.lineTo(44,85);collar.lineTo(36,85);collar.close();canvas.drawPath(collar,p);
        fill(canvas,0xFF6FA9E8);canvas.drawCircle(40,78,3,p);
        canvas.restore();
    }
}