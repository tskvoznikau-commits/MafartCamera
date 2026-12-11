package com.mafart.camera;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;
class Glass{
 static int dp(Context c,int v){return Math.round(v*c.getResources().getDisplayMetrics().density);}
 static TextView button(Context c,String s,boolean on){
  TextView t=new TextView(c);t.setText(s);t.setTextColor(-1);t.setTextSize(16);t.setGravity(17);
  t.setPadding(dp(c,18),dp(c,10),dp(c,18),dp(c,10));style(t,on);return t;}
 static void style(TextView t,boolean on){
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
   on?new int[]{0xAAFFFFFF,0x558FB8FF}:new int[]{0x55FFFFFF,0x18FFFFFF});
  g.setCornerRadius(dp(t.getContext(),40));g.setStroke(dp(t.getContext(),1),0x99FFFFFF);t.setBackground(g);}
}
