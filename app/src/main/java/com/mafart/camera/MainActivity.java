package com.mafart.camera;
import android.Manifest;
import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.*;
import androidx.camera.mlkit.vision.MlKitAnalyzer;
import androidx.camera.video.*;
import androidx.camera.view.*;
import androidx.camera.view.video.AudioConfig;
import androidx.core.content.ContextCompat;
import com.google.mlkit.vision.face.*;
import java.io.*;
import java.util.*;

public class MainActivity extends AppCompatActivity{
 LifecycleCameraController cam; Recording rec; FaceDetector detector;
 boolean portrait,video,front;
 List<Rect> faces=new ArrayList<>();
 View overlay,shutter; LinearLayout modes,sub;

 @Override protected void onCreate(Bundle b){
  super.onCreate(b);
  if(granted(Manifest.permission.CAMERA))start();
  else requestPermissions(new String[]{Manifest.permission.CAMERA,Manifest.permission.RECORD_AUDIO},1);
 }
 boolean granted(String p){return checkSelfPermission(p)==0;}
 @Override public void onRequestPermissionsResult(int c,String[] p,int[] r){
  super.onRequestPermissionsResult(c,p,r);
  if(granted(Manifest.permission.CAMERA))start();
  else new AlertDialog.Builder(this).setMessage("Извини, без камеры мы не сможем работать. До свидания!")
   .setCancelable(false).setPositiveButton("Выйти",(d,w)->finishAffinity()).show();
 }
 int dp(int v){return Glass.dp(this,v);}
 void start(){
  String a=getIntent().getAction();
  video=MediaStore.ACTION_VIDEO_CAPTURE.equals(a)||MediaStore.INTENT_ACTION_VIDEO_CAMERA.equals(a);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xFF000000);root.setFitsSystemWindows(true);
  modes=row();root.addView(modes);
  FrameLayout mid=new FrameLayout(this);
  PreviewView pv=new PreviewView(this);mid.addView(pv);
  Paint yellow=new Paint(1);yellow.setColor(Color.YELLOW);yellow.setStyle(Paint.Style.STROKE);yellow.setStrokeWidth(dp(3));
  overlay=new View(this){@Override protected void onDraw(Canvas c){
   if(portrait)for(Rect f:faces){int h=Math.max(f.width(),f.height())/2;
    c.drawRect(f.centerX()-h,f.centerY()-h,f.centerX()+h,f.centerY()+h,yellow);}}};
  mid.addView(overlay);
  root.addView(mid,new LinearLayout.LayoutParams(-1,0,1));
  sub=row();root.addView(sub);
  FrameLayout bar=new FrameLayout(this);bar.setPadding(dp(20),dp(8),dp(20),dp(16));
  TextView gal=Glass.button(this,"🖼",false),flip=Glass.button(this,"🔄",false);
  Paint p=new Paint(1);p.setTextAlign(Paint.Align.CENTER);
  shutter=new View(this){@Override protected void onDraw(Canvas c){
   float x=getWidth()/2f,r=x-dp(4);
   p.setColor(-1);c.drawCircle(x,x,x,p);p.setColor(0xFF000000);c.drawCircle(x,x,r,p);
   p.setColor(portrait?0xFF1E88E5:video?0xFFE53935:-1);
   if(rec!=null)c.drawRoundRect(x/2,x/2,x*1.5f,x*1.5f,dp(6),dp(6),p);
   else{c.drawCircle(x,x,r-dp(4),p);
    if(portrait){p.setTextSize(x*.8f);p.setColor(-1);c.drawText("🙂",x,x*1.28f,p);}}}};
  bar.addView(gal,new FrameLayout.LayoutParams(-2,-2,Gravity.START|Gravity.CENTER_VERTICAL));
  bar.addView(shutter,new FrameLayout.LayoutParams(dp(76),dp(76),17));
  bar.addView(flip,new FrameLayout.LayoutParams(-2,-2,Gravity.END|Gravity.CENTER_VERTICAL));
  root.addView(bar);setContentView(root);

  cam=new LifecycleCameraController(this);
  detector=FaceDetection.getClient(new FaceDetectorOptions.Builder().setMinFaceSize(.08f).build());
  cam.setImageAnalysisAnalyzer(ContextCompat.getMainExecutor(this),new MlKitAnalyzer(
   Collections.singletonList(detector),ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
   ContextCompat.getMainExecutor(this),res->{
    faces.clear();List<Face> l=res.getValue(detector);
    if(l!=null)for(Face f:l)faces.add(f.getBoundingBox());
    overlay.invalidate();}));
  apply();cam.bindToLifecycle(this);pv.setController(cam);

  gal.setOnClickListener(v->{if(rec==null)startActivity(new Intent(this,GalleryActivity.class));});
  flip.setOnClickListener(v->{if(rec!=null)return;
   CameraSelector s=front?CameraSelector.DEFAULT_BACK_CAMERA:CameraSelector.DEFAULT_FRONT_CAMERA;
   try{cam.setCameraSelector(s);front=!front;}catch(Exception e){toast("Камера недоступна");}});
  shutter.setOnClickListener(v->{if(video)record();else photo();});
 }
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(17);l.setPadding(0,dp(8),0,dp(8));return l;}
 void chip(LinearLayout l,String s,boolean on,Runnable r){
  TextView t=Glass.button(this,s,on);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(dp(5),0,dp(5),0);
  t.setOnClickListener(v->{if(rec==null){r.run();apply();}});l.addView(t,p);
 }
 void apply(){
  modes.removeAllViews();sub.removeAllViews();
  chip(modes,"Видео",video&&!portrait,()->{video=true;portrait=false;});
  chip(modes,"Фото",!video&&!portrait,()->{video=false;portrait=false;});
  chip(modes,"Портрет",portrait,()->portrait=true);
  if(portrait){chip(sub,"Фото",!video,()->video=false);chip(sub,"Видео",video,()->video=true);}
  int use=video?CameraController.VIDEO_CAPTURE:CameraController.IMAGE_CAPTURE;
  try{cam.setEnabledUseCases(portrait?use|CameraController.IMAGE_ANALYSIS:use);}
  catch(Exception e){cam.setEnabledUseCases(use);toast("Рамка лица в этом режиме не поддерживается");}
  faces.clear();overlay.invalidate();shutter.invalidate();
 }
 ContentValues values(String type){
  ContentValues v=new ContentValues();
  v.put("_display_name","Mafart_"+System.currentTimeMillis());v.put("mime_type",type);
  v.put("relative_path","DCIM/MafartCamera");return v;
 }
 void toast(String s){Toast.makeText(this,s,0).show();}
 void photo(){
  cam.takePicture(new ImageCapture.OutputFileOptions.Builder(getContentResolver(),
    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values("image/jpeg")).build(),
   ContextCompat.getMainExecutor(this),new ImageCapture.OnImageSavedCallback(){
    public void onImageSaved(ImageCapture.OutputFileResults r){toast("Сохранено в галерею");done(r.getSavedUri());}
    public void onError(ImageCaptureException e){toast("Не удалось сделать фото");}});
 }
 @android.annotation.SuppressLint("MissingPermission")
 void record(){
  if(rec!=null){rec.stop();return;}
  if(cam.isRecording())return;
  rec=cam.startRecording(new MediaStoreOutputOptions.Builder(getContentResolver(),MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
    .setContentValues(values("video/mp4")).build(),
   AudioConfig.create(granted(Manifest.permission.RECORD_AUDIO)),ContextCompat.getMainExecutor(this),e->{
    if(e instanceof VideoRecordEvent.Finalize){
     VideoRecordEvent.Finalize f=(VideoRecordEvent.Finalize)e;rec=null;shutter.invalidate();
     Uri u=f.getOutputResults().getOutputUri();
     if(!Uri.EMPTY.equals(u)){toast("Видео сохранено");done(u);}else toast("Ошибка записи");}});
  shutter.invalidate();
 }
 // ответ другому приложению, которое попросило снять фото или видео
 void done(Uri u){
  String a=getIntent().getAction();
  boolean img=MediaStore.ACTION_IMAGE_CAPTURE.equals(a);
  if(!img&&!MediaStore.ACTION_VIDEO_CAPTURE.equals(a))return;
  Uri out=getIntent().getParcelableExtra(MediaStore.EXTRA_OUTPUT);
  Intent r=new Intent();
  try{
   if(out!=null){try(InputStream i=getContentResolver().openInputStream(u);OutputStream o=getContentResolver().openOutputStream(out)){
     android.os.FileUtils.copy(i,o);}}
   else if(img)r.putExtra("data",getContentResolver().loadThumbnail(u,new android.util.Size(320,320),null));
   else r.setData(u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   setResult(RESULT_OK,r);
  }catch(IOException e){setResult(RESULT_CANCELED);}
  finish();
 }
}
