package com.sagorexa.app;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.view.*;
import android.os.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class MainActivity extends Activity {
 static final String SITE="https://sagorexamnyc.com/";
 final ArrayDeque<Runnable> stack=new ArrayDeque<>();
 LinearLayout box; SharedPreferences prefs; CountDownTimer timer;
 interface Cb{ void ok(JSONObject r) throws Exception; }

 public void onCreate(Bundle b){ super.onCreate(b); prefs=getSharedPreferences("s",0); splash(); }
 void go(Runnable r){ stack.push(r); r.run(); }
 void back(){ stop(); stack.pop(); stack.peek().run(); }
 void reset(){ stop(); stack.clear(); go(this::home); }
 void stop(){ if(timer!=null) timer.cancel(); timer=null; }
 public void onBackPressed(){
  if(timer!=null) ask("Leave the exam? Answers will be lost.",this::back);
  else if(stack.size()>1) back(); else super.onBackPressed();
 }
 void ask(String m,Runnable yes){ new AlertDialog.Builder(this).setMessage(m).setPositiveButton("Yes",(d,w)->yes.run()).setNegativeButton("No",null).show(); }
 void toast(String m){ Toast.makeText(this,m,Toast.LENGTH_LONG).show(); }

 static final int BLUE=0xff007bff, CYAN=0xff00c6ff, NAVY=0xff153a5b, GREEN=0xff198754, RED=0xffdc3545;
 int dp(int v){ return Math.round(v*getResources().getDisplayMetrics().density); }
 GradientDrawable bg(int color,int radius){ GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(radius)); return g; }
 GradientDrawable grad(int radius){ GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{BLUE,CYAN}); g.setCornerRadius(dp(radius)); return g; }
 LinearLayout col(){ LinearLayout l=new LinearLayout(this); l.setOrientation(1); return l; }
 ImageView logo(int size){ ImageView i=new ImageView(this); i.setImageResource(R.drawable.icon_fg); i.setScaleType(ImageView.ScaleType.CENTER_CROP); i.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size))); return i; }
 void splash(){
  LinearLayout l=col(); l.setGravity(17); l.setBackgroundColor(-1);
  ImageView i=logo(260); l.addView(i); setContentView(l);
  i.setAlpha(0f); i.setScaleX(.6f); i.setScaleY(.6f); i.animate().alpha(1).scaleX(1).scaleY(1).setDuration(600);
  i.postDelayed(()->{ go(this::home); checkUpdate(); },1000);
 }
 void page(String title){
  LinearLayout root=col(); root.setFitsSystemWindows(true); root.setBackgroundColor(0xfff4f6fa);
  LinearLayout nav=new LinearLayout(this); nav.setGravity(16); nav.setBackgroundColor(-1); nav.setElevation(dp(4)); nav.setPadding(dp(8),0,dp(8),0);
  nav.addView(logo(60));
  TextView who=new TextView(this); who.setText(prefs.getString("name","")); who.setTypeface(null,Typeface.BOLD); who.setTextColor(NAVY); who.setGravity(8388629); nav.addView(who,new LinearLayout.LayoutParams(0,-2,1));
  root.addView(nav);
  ScrollView sc=new ScrollView(this); LinearLayout all=col(); sc.addView(all);
  TextView h=new TextView(this); h.setText(title); h.setTextSize(24); h.setTypeface(null,Typeface.BOLD); h.setTextColor(-1); h.setGravity(17); h.setBackground(grad(0)); h.setPadding(dp(20),dp(28),dp(20),dp(28)); all.addView(h);
  box=col(); box.setPadding(dp(16),dp(12),dp(16),dp(12)); all.addView(box);
  TextView f=new TextView(this); f.setText("© 2025 Dhaka web Host Ltd. All rights reserved."); f.setTextSize(12); f.setGravity(17); f.setPadding(0,dp(24),0,dp(24)); all.addView(f);
  root.addView(sc,new LinearLayout.LayoutParams(-1,0,1)); setContentView(root);
  box.setAlpha(0f); box.setTranslationY(dp(24)); box.animate().alpha(1).translationY(0).setDuration(220);
 }
 LinearLayout card(){
  LinearLayout parent=box, c=col(); c.setBackground(bg(-1,14)); c.setElevation(dp(3)); c.setPadding(dp(16),dp(10),dp(16),dp(12));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,dp(8),0,dp(8)); parent.addView(c,p); box=c; return parent;
 }
 TextView text(String t,int size){ TextView v=new TextView(this); v.setText(t); v.setTextSize(size); v.setTextColor(0xff212529); if(size>=18) v.setTypeface(null,Typeface.BOLD); v.setPadding(0,dp(6),0,dp(6)); box.addView(v); return v; }
 Button btn(String t,Runnable r){ return btn(t,BLUE,r); }
 Button btn(String t,int color,Runnable r){
  Button v=new Button(this); v.setText(t); v.setAllCaps(false); v.setTextColor(-1); v.setTextSize(16);
  v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55ffffff),bg(color,10),null));
  v.setOnClickListener(x->r.run()); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48)); p.setMargins(0,dp(6),0,dp(4)); box.addView(v,p); return v;
 }
 EditText input(String hint,int type){
  EditText e=new EditText(this); e.setHint(hint); e.setInputType(type); GradientDrawable g=bg(-1,10); g.setStroke(dp(1),0xffced4da); e.setBackground(g); e.setPadding(dp(14),dp(12),dp(14),dp(12));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,dp(6),0,dp(6)); box.addView(e,p); return e;
 }
 static String str(EditText e){ return e.getText().toString(); }
 static JSONObject j(Object... kv){ JSONObject o=new JSONObject(); try{ for(int i=0;i<kv.length;i+=2) o.put((String)kv[i],kv[i+1]); }catch(JSONException e){} return o; }
 void open(String url){ try{ startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url))); }catch(Exception e){ toast("No app can open this"); } }

 static String read(InputStream in) throws IOException { try(Scanner s=new Scanner(in,"UTF-8").useDelimiter("\\A")){ return s.hasNext()?s.next():""; } }
 void api(String action,JSONObject body,Cb cb){
  Runnable current=stack.peek();
  try{ body.put("action",action).put("token",prefs.getString("token","")); }catch(JSONException e){}
  new Thread(()->{
   try{
    HttpURLConnection c=(HttpURLConnection)new URL(SITE+"app-api.php").openConnection();
    c.setConnectTimeout(20000); c.setReadTimeout(30000); c.setDoOutput(true);
    c.getOutputStream().write(body.toString().getBytes("UTF-8"));
    int code=c.getResponseCode();
    JSONObject r=new JSONObject(read(code<400?c.getInputStream():c.getErrorStream()));
    runOnUiThread(()->{
     try{
      if(code==401){ prefs.edit().clear().apply(); reset(); }
      if(r.has("error")) toast(r.getString("error")); else if(current==stack.peek()) cb.ok(r);
     }catch(Exception e){ toast("Unexpected data"); }
    });
   }catch(Exception e){ runOnUiThread(()->toast("Connection failed. Please try again.")); }
  }).start();
 }
 void signIn(JSONObject r) throws Exception { prefs.edit().putString("token",r.getString("token")).putBoolean("admin",r.getBoolean("admin")).putString("name",r.optString("name")).apply(); reset(); }
 void home(){
  if(!prefs.contains("token")){
   page("Prepare for Your NYC & USA Exams with Ease");
   btn("🎓  Student Login",()->go(()->login(false)));
   btn("🔐  Admin Login",NAVY,()->go(()->login(true)));
   return;
  }
  if(prefs.getBoolean("admin",false)){ dashboard(); return; }
  page("SAGOR EXAM NYC");
  ViewFlipper f=new ViewFlipper(this);
  for(String m:new String[]{"📖 Read & Download Guides\n📝 Practice Tests\n✅ Instant Feedback","Practice Anytime, Anywhere\nYour success starts with the right preparation."}){ TextView v=new TextView(this); v.setText(m); v.setTextSize(17); v.setGravity(17); v.setTextColor(-1); v.setBackground(grad(14)); v.setPadding(dp(12),dp(22),dp(12),dp(22)); f.addView(v); }
  f.setInAnimation(this,android.R.anim.slide_in_left); f.setOutAnimation(this,android.R.anim.slide_out_right); f.setFlipInterval(3500); f.startFlipping(); box.addView(f);
  section("📚 Course Guides","course_guides_name"); section("🎯 Practice Tests","exam_type_info");
  btn("📊 Examination History",()->go(()->results("")));
  btn("Logout",RED,this::logout);
 }
 void logout(){ ask("Log out?",()->{ prefs.edit().clear().apply(); reset(); }); }
 void section(String title,String t){
  text(title,22).setGravity(17); LinearLayout holder=col(); box.addView(holder);
  api("list",j("t",t),r->{
   JSONArray a=r.getJSONArray("rows"); LinearLayout main=box; box=holder;
   for(int i=0;i<a.length();i++){
    JSONObject o=a.getJSONObject(i); String id=o.getString("id"), name=label(o); LinearLayout p=card(); text(name,18);
    String child=t.equals("exam_type_info")?"exam_information":"course_guides_information";
    btn("Read More",t.equals("exam_type_info")?GREEN:BLUE,()->go(()->browse(child,id,name))); box=p;
   }
   box=main;
  });
 }
 void login(boolean admin){
  page(admin?"Admin Login":"Student Login"); LinearLayout p=card();
  EditText e=input("Email Address",33), pw=input("Password",129);
  btn("Login",admin?NAVY:BLUE,()->api("login",j("email",str(e),"password",str(pw),"admin",admin),this::signIn));
  if(!admin){
   btn("Register",GREEN,()->go(this::register));
   btn("Forgot Password?",0xff6c757d,()->api("forgot",j("email",str(e)),r->toast("If that email is registered, a reset link has been sent.")));
  }
  box=p;
 }
 void register(){
  page("Register"); LinearLayout card=card();
  EditText n=input("Name",1), e=input("Email",33), ph=input("Phone",3), a=input("Address",1), p=input("Password (6+)",129);
  btn("Register",GREEN,()->api("register",j("name",str(n),"email",str(e),"phone",str(ph),"address",str(a),"password",str(p)),this::signIn)); box=card;
 }
 void dashboard(){
  page("Admin Dashboard");
  api("stats",j(),r->{ for(String k:new String[]{"Participants","Course Guides","Exams","Questions"}){ LinearLayout p=card(); text(r.optString(k),28).setTextColor(BLUE); text(k,14); box=p; }
   text("Setting",20);
   btn("Course Guides & Information",()->go(()->manage("course_guides_name","")));
   btn("Practice Tests, Exams & Questions",()->go(()->manage("exam_type_info","")));
   btn("Total Participant",()->go(()->manage("registration_information","")));
   btn("Payment History",()->go(()->manage("course_payment_history","")));
   btn("Change Password",NAVY,()->go(this::password));
   btn("Logout",RED,this::logout);
  });
 }
 void password(){
  page("Change Password"); EditText a=input("Current password",129), b=input("New password (6+)",129);
  btn("Save",()->api("password",j("old",str(a),"new",str(b)),r->{ toast("Password changed"); back(); }));
 }
 static String label(JSONObject o){ for(String k:new String[]{"invoice_id","title","exam_name","question_name","name","exam_type"}){ String v=o.optString(k); if(!o.isNull(k)&&v.length()>0) return v; } return "#"+o.optString("id"); }

 void browse(String t,String parent,String title){
  page(title);
  api("list",j("t",t,"p",parent),r->{
   JSONArray a=r.getJSONArray("rows");
   if(a.length()==0) text("Nothing here yet.",16);
   for(int i=0;i<a.length();i++){
    JSONObject o=a.getJSONObject(i); String id=o.getString("id"), name=label(o); LinearLayout p=card(); text(name,18);
    if(!o.isNull("price")) text("$ "+o.optString("price")+"  •  Free for now",14).setTextColor(GREEN);
    if(t.equals("exam_information")){
     btn("▶ View Result",()->go(()->results(id)));
     btn("▶ Start Test",GREEN,()->ask("Start "+name+"?",()->go(()->exam(id,name))));
    } else { file(o,"photo","English"); file(o,"photo_bangla","Bangla"); }
    box=p;
   }
  });
 }
 void file(JSONObject o,String key,String lang){
  String f=o.optString(key);
  if(!o.isNull(key)&&f.length()>0) btn("📥 Read and download ("+lang+")",()->open(SITE+"ExamDoc/"+Uri.encode(f)));
 }
 void exam(String id,String name){
  page(name);
  api("exam",j("id",id),r->{
   JSONArray a=r.getJSONArray("rows"); ArrayList<RadioGroup> groups=new ArrayList<>();
   text("Total Marks: 100",20).setTextColor(RED); TextView clock=text("",20); clock.setTextColor(RED);
   for(int i=0;i<a.length();i++){
    JSONObject q=a.getJSONObject(i); LinearLayout p=card(); text((i+1)+". "+q.getString("question_name"),18);
    String photo=q.optString("photo");
    if(!q.isNull("photo")&&photo.length()>0) btn("View picture",()->open(SITE+"ExamDoc/"+Uri.encode(photo)));
    RadioGroup g=new RadioGroup(this); g.setTag(q.getInt("id"));
    for(int n=1;n<=4;n++){ RadioButton b=new RadioButton(this); b.setId(n); b.setText(q.optString("question_"+n)); g.addView(b); }
    box.addView(g); groups.add(g); box=p;
   }
   Runnable send=()->{
    stop(); JSONArray ans=new JSONArray();
    for(RadioGroup g:groups){ int n=g.getCheckedRadioButtonId(); ans.put(j("question",g.getTag(),"answer",n<1?"":""+"abcd".charAt(n-1))); }
    submit(id,ans);
   };
   btn("Submit",()->ask("Submit your answers?",send));
   timer=new CountDownTimer(r.getInt("minutes")*60000L,1000){
    public void onTick(long ms){ clock.setText(String.format(Locale.US,"Time left %02d:%02d",ms/60000,ms/1000%60)); }
    public void onFinish(){ send.run(); }
   }.start();
  });
 }
 void submit(String id,JSONArray ans){
  stack.pop(); go(()->{ page("Submit exam"); text("If sending fails, tap Retry.",16); btn("Retry",()->send(id,ans)); send(id,ans); });
 }
 void send(String id,JSONArray ans){
  api("submit",j("id",id,"answers",ans),r->{ String rid=r.getString("id"); stack.pop(); go(()->review(rid)); });
 }
 void results(String exam){
  page("Examination History");
  api("results",j("id",exam),r->{
   JSONArray a=r.getJSONArray("rows");
   for(int i=0;i<a.length();i++){
    JSONObject o=a.getJSONObject(i); LinearLayout p=card(); text(o.optString("exam_name"),18); text(o.optString("exam_date"),14);
    btn("View Result",()->go(()->review(o.optString("id")))); box=p;
   }
   if(a.length()==0) text("No exams taken yet.",16);
  });
 }
 void review(String id){
  page("Result");
  api("review",j("id",id),r->{
   long s=Math.round(r.optDouble("marks",0)*100/Math.max(1,r.optInt("total",50))); LinearLayout top=card();
   text("Total Mark: 100",18); text("You Get: "+s,18); text("Result: "+(s>=70?"Passed":"Fail"),24).setTextColor(s>=70?GREEN:RED); box=top;
   text("Correct Answer",20).setGravity(17);
   JSONArray a=r.getJSONArray("rows");
   for(int i=0;i<a.length();i++){
    JSONObject q=a.getJSONObject(i); LinearLayout p=card(); text((i+1)+". "+q.optString("question_name"),18);
    for(int n=1;n<=4;n++){
     String l=""+"abcd".charAt(n-1); boolean right=l.equals(q.optString("answer")), mine=l.equals(q.optString("mine"));
     TextView v=text(l+". "+q.optString("question_"+n)+(right?"  ✔":"")+(mine?"  (your answer)":""),16);
     if(right) v.setTextColor(GREEN); else if(mine) v.setTextColor(RED);
    }
    box=p;
   }
  });
 }
 void manage(String t,String parent){
  page("Manage "+t.replace("_information","").replace("_info","").replace('_',' '));
  api("list",j("t",t,"p",parent),r->{
   JSONArray a=r.getJSONArray("rows"), cols=r.getJSONArray("cols");
   String child=t.equals("course_guides_name")?"course_guides_information":t.equals("exam_type_info")?"exam_information":t.equals("exam_information")?"question_information":null;
   boolean ro=t.equals("course_payment_history");
   if(ro){ for(int i=0;i<a.length();i++){ JSONObject o=a.getJSONObject(i); LinearLayout p=card(); text(label(o),18); text("$ "+o.optString("amount")+"  •  "+o.optString("status")+"  •  "+o.optString("date"),14); box=p; } return; }
   if(!t.equals("registration_information")) btn("➕ Add new",()->go(()->form(t,parent,cols,null)));
   for(int i=0;i<a.length();i++){
    JSONObject o=a.getJSONObject(i); String id=o.getString("id");
    ArrayList<String> ops=new ArrayList<>(Arrays.asList("Edit","Delete")); if(child!=null) ops.add("Open");
    btn(label(o),()->new AlertDialog.Builder(this).setItems(ops.toArray(new String[0]),(d,w)->{
     if(w==0) go(()->form(t,parent,cols,o));
     else if(w==1) ask("Delete this item?",()->api("delete",j("t",t,"id",id),x->stack.peek().run()));
     else go(()->manage(child,id));
    }).show());
   }
  });
 }
 void form(String t,String parent,JSONArray cols,JSONObject o){
  page(o==null?"Add new":"Edit");
  String link=t.equals("course_guides_information")?"course_guidens_id":t.equals("exam_information")?"exam_type":t.equals("question_information")?"exam_id":"";
  ArrayList<EditText> fields=new ArrayList<>();
  for(int i=0;i<cols.length();i++){
   String c=cols.optString(i); text(c.replace('_',' ')+(c.equals("answer")?" (a, b, c or d)":""),14);
   EditText e=input("",0x20001);
   e.setText(o!=null?(o.isNull(c)?"":o.optString(c)):c.equals(link)?parent:"");
   e.setTag(c); fields.add(e);
  }
  btn("Save",()->{
   JSONObject d=new JSONObject();
   for(EditText e:fields) if(o!=null||str(e).length()>0) try{ d.put((String)e.getTag(),str(e)); }catch(JSONException x){}
   api("save",j("t",t,"id",o==null?"":o.optString("id"),"data",d),x->back());
  });
 }
 void checkUpdate(){
  if(BuildConfig.REPO.isEmpty()) return;
  new Thread(()->{
   try{
    String base="https://github.com/"+BuildConfig.REPO+"/releases/latest/download/";
    JSONObject v=new JSONObject(read(new URL(base+"version.json").openStream()));
    if(v.getInt("code")>BuildConfig.VERSION_CODE) runOnUiThread(()->ask("A new version is available. Update now?",()->open(base+"Sagor-Exam-NYC.apk")));
   }catch(Exception ignored){}
  }).start();
 }
}
