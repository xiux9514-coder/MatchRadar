package com.matchradar.app;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Chibi Shiroha based on the user's reference: long silver hair, vivid blue eyes,
 * dark twin hairpins, a pink back ribbon, pale summer dress and watermelon ice pop. */
public final class ShirohaMascotView extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    public ShirohaMascotView(Context c){super(c);setContentDescription("鸣濑白羽 Q版头像，点击查看");}
    private void fill(int color){p.setColor(color);p.setStyle(Paint.Style.FILL);}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);c.save();c.scale(getWidth()/80f,getHeight()/88f);
        // flowing silver hair behind her
        fill(0xFFE4EAF2);c.drawOval(new RectF(8,5,72,78),p);
        Path h=new Path();h.moveTo(18,25);h.cubicTo(2,40,5,69,10,84);h.cubicTo(20,75,22,55,24,42);h.close();c.drawPath(h,p);
        h.reset();h.moveTo(60,24);h.cubicTo(78,40,75,70,69,84);h.cubicTo(60,73,58,54,56,42);h.close();c.drawPath(h,p);
        // soft pink ribbon behind the right side
        h.reset();h.moveTo(62,17);h.lineTo(76,10);h.lineTo(72,27);h.close();fill(0xFFE9AAB8);c.drawPath(h,p);
        h.reset();h.moveTo(62,19);h.lineTo(76,32);h.lineTo(62,29);h.close();fill(0xFFF3C1C9);c.drawPath(h,p);
        // face and silver fringe
        fill(0xFFFFE5D9);c.drawOval(new RectF(19,18,61,62),p);
        fill(0xFFF5F7FA);h.reset();h.moveTo(13,38);h.cubicTo(8,9,27,3,43,5);h.cubicTo(67,4,72,20,66,40);h.cubicTo(57,33,55,22,51,18);h.cubicTo(46,31,43,38,39,41);h.cubicTo(36,29,34,24,31,21);h.cubicTo(25,32,21,37,13,38);h.close();c.drawPath(h,p);
        // long side locks
        fill(0xFFD5DDE8);h.reset();h.moveTo(17,30);h.cubicTo(7,47,13,69,22,79);h.cubicTo(18,59,22,48,24,40);h.close();c.drawPath(h,p);
        h.reset();h.moveTo(62,30);h.cubicTo(75,48,68,70,59,80);h.cubicTo(64,59,58,47,56,39);h.close();c.drawPath(h,p);
        // bright blue eyes and highlights
        fill(0xFF2477D5);c.drawOval(new RectF(27,38,36,51),p);c.drawOval(new RectF(46,38,55,51),p);
        fill(0xFF72D5FF);c.drawOval(new RectF(29,40,34,48),p);c.drawOval(new RectF(48,40,53,48),p);
        fill(Color.WHITE);c.drawCircle(31,41,2,p);c.drawCircle(50,41,2,p);
        fill(0xFFFFA9B6);c.drawOval(new RectF(21,51,29,54),p);c.drawOval(new RectF(53,51,61,54),p);
        // two dark hairpins at the right temple
        fill(0xFF566273);c.drawRoundRect(new RectF(56,32,65,34),1,1,p);c.drawRoundRect(new RectF(57,36,65,38),1,1,p);
        // pale blue summer dress
        fill(0xFFEAF4FB);h.reset();h.moveTo(28,63);h.lineTo(52,63);h.cubicTo(57,71,63,78,66,88);h.lineTo(14,88);h.cubicTo(20,76,25,68,28,63);h.close();c.drawPath(h,p);
        // watermelon ice pop beside her cheek
        c.save();c.rotate(24,13,48);fill(0xFFB98254);c.drawRoundRect(new RectF(10,49,13,64),2,2,p);fill(0xFFE94F68);c.drawRoundRect(new RectF(4,31,19,52),6,6,p);fill(0xFF72B95C);c.drawRect(new RectF(4,48,19,52),p);fill(0xFF28384B);c.drawCircle(8,39,0.8f,p);c.drawCircle(14,43,0.8f,p);c.restore();
        c.restore();
    }
}