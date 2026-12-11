package com.mafart.camera;
import android.content.ContentUris;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.util.*;

public class GalleryActivity extends AppCompatActivity{
 List<Uri> uris=new ArrayList<>();List<Boolean> videos=new ArrayList<>();
 int pos;float downX,downY;
 ImageView image;VideoView player;TextView count;FrameLayout root;

 @Override protected void onCreate(Bundle b){
  super.onCreate(b);
  root=new FrameLayout(this);root.setBackgroundColor(0xFF000000);root.setFitsSystemWindows(true);
  image=new ImageView(this);root.addView(image,-1,-1);
  player=new VideoView(this);root.addView(player,new FrameLayout.LayoutParams(-1,-1,17));
  MediaController mc=new MediaController(this);mc.setAnchorView(player);player.setMediaController(mc);
  player.setOnPreparedListener(m->{player.start();mc.show();});
  TextView exit=Glass.button(this,"✕ Выйти",false);exit.setOnClickListener(v->finish());
  root.addView(exit,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START));
  count=Glass.button(this,"",false);
  root.addView(count,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END));
  setContentView(root);
  Uri all=MediaStore.Files.getContentUri("external");
  try(Cursor c=getContentResolver().query(all,new String[]{"_id","media_type"},
    "relative_path LIKE 'DCIM/MafartCamera%' AND media_type IN (1,3)",null,"date_added DESC")){
   while(c!=null&&c.moveToNext()){
    boolean v=c.getInt(1)==3;videos.add(v);
    uris.add(ContentUris.withAppendedId(v?MediaStore.Video.Media.EXTERNAL_CONTENT_URI:MediaStore.Images.Media.EXTERNAL_CONTENT_URI,c.getLong(0)));
   }
  }
  show();
 }
 void show(){
  player.stopPlayback();
  if(uris.isEmpty()){count.setText("Пока пусто");player.setVisibility(8);return;}
  boolean v=videos.get(pos);
  player.setVisibility(v?0:8);image.setVisibility(v?8:0);
  if(v)player.setVideoURI(uris.get(pos));else image.setImageURI(uris.get(pos));
  count.setText((pos+1)+" / "+uris.size());
 }
 @Override public boolean dispatchTouchEvent(MotionEvent e){
  if(e.getAction()==0){downX=e.getX();downY=e.getY();}
  if(e.getAction()==1){
   float dx=e.getX()-downX;
   if(Math.abs(dx)>Glass.dp(this,70)&&Math.abs(dx)>Math.abs(e.getY()-downY)){
    int n=pos+(dx<0?1:-1);
    if(n>=0&&n<uris.size()){pos=n;show();}
   }
  }
  return super.dispatchTouchEvent(e);
 }
}
