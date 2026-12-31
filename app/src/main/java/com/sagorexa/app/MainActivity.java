package com.sagorexa.app;
import android.app.*;
import android.content.*;
import android.net.Uri;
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

 public void onCreate(Bundle b){ super.onCreate(b); prefs=getSharedPreferences("s",0); go(this::home); checkUpdate(); }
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

 void page(String title){
  ScrollView s=new ScrollView(this); box=new LinearLayout(this); box.setOrientation(1); box.setPadding(40,30,40,60);
  s.addView(box); s.setFitsSystemWindows(true); setContentView(s);
  text(title,24).setTextColor(0xff007bff);
 }
 TextView text(String t,int size){ TextView v=new TextView(this); v.setText(t); v.setTextSize(size); v.setPadding(0,16,0,16); box.addView(v); return v; }
 Button btn(String t,Runnable r){ Button v=new Button(this); v.setText(t); v.setAllCaps(false); v.setOnClickListener(x->r.run()); box.addView(v); return v; }
 EditText input(String hint,int type){ EditText e=new EditText(this); e.setHint(hint); e.setInputType(type); box.addView(e); return e; }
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
 void signIn(JSONObject r) throws Exception { prefs.edit().putString("token",r.getString("token")).putBoolean("admin",r.getBoolean("admin")).apply(); reset(); }

 void home(){
  page("SAGOR EXAM NYC");
  if(!prefs.contains("token")){
   EditText e=input("Email",33), p=input("Password",129);
   btn("Login",()->api("login",j("email",str(e),"password",str(p)),this::signIn));
   btn("Create account",()->go(this::register));
   btn("Forgot password",()->open(SITE));
   btn("Admin login",()->api("login",j("email",str(e),"password",str(p),"admin",true),this::signIn));
  } else {
   if(prefs.getBoolean("admin",false)){
    btn("Manage course guides",()->go(()->manage("course_guides_name","")));
    btn("Manage exams and questions",()->go(()->manage("exam_type_info","")));
    btn("Manage students",()->go(()->manage("registration_information","")));
   } else {
    btn("📚 Course Guides",()->go(()->browse("course_guides_name","","Course Guides")));
    btn("🎯 Practice Tests",()->go(()->browse("exam_type_info","","Practice Tests")));
    btn("📊 My Results",()->go(this::results));
   }
   btn("Logout",()->{ prefs.edit().clear().apply(); reset(); });
  }
 }
 void register(){
  page("Create account");
  EditText n=input("Name",1), e=input("Email",33), ph=input("Phone",3), a=input("Address",1), p=input("Password (6+)",129);
  btn("Register",()->api("register",j("name",str(n),"email",str(e),"phone",str(ph),"address",str(a),"password",str(p)),this::signIn));
 }
 static String label(JSONObject o){ for(String k:new String[]{"title","exam_name","question_name","name","exam_type"}){ String v=o.optString(k); if(!o.isNull(k)&&v.length()>0) return v; } return "#"+o.optString("id"); }

 void browse(String t,String parent,String title){
  page(title);
  api("list",j("t",t,"p",parent),r->{
   JSONArray a=r.getJSONArray("rows");
   if(a.length()==0) text("Nothing here yet.",16);
   for(int i=0;i<a.length();i++){
    JSONObject o=a.getJSONObject(i); String id=o.getString("id"), name=label(o);
    if(t.equals("course_guides_name")) btn(name,()->go(()->browse("course_guides_information",id,name)));
    else if(t.equals("exam_type_info")) btn(name,()->go(()->browse("exam_information",id,name)));
    else if(t.equals("exam_information")) btn("▶ "+name,()->ask("Start "+name+"?",()->go(()->exam(id,name))));
    else { text(name,18); file(o,"photo","English"); file(o,"photo_bangla","Bangla"); }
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
   TextView clock=text("",20); clock.setTextColor(0xffdd0000);
   for(int i=0;i<a.length();i++){
    JSONObject q=a.getJSONObject(i); text((i+1)+". "+q.getString("question_name"),18);
    String photo=q.optString("photo");
    if(!q.isNull("photo")&&photo.length()>0) btn("View picture",()->open(SITE+"ExamDoc/"+Uri.encode(photo)));
    RadioGroup g=new RadioGroup(this); g.setTag(q.getInt("id"));
    for(int n=1;n<=4;n++){ RadioButton b=new RadioButton(this); b.setId(n); b.setText(q.optString("question_"+n)); g.addView(b); }
    box.addView(g); groups.add(g);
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
  api("submit",j("id",id,"answers",ans),r->{
   int s=r.getInt("score"); stack.pop();
   go(()->{ page(s>=70?"Passed":"Failed"); text("You scored "+s+" out of 100",20); btn("My results",()->go(this::results)); });
  });
 }
 void results(){
  page("My Results");
  api("results",j(),r->{
   JSONArray a=r.getJSONArray("rows");
   for(int i=0;i<a.length();i++){
    JSONObject o=a.getJSONObject(i); long s=Math.round(o.optDouble("marks",0)*100/Math.max(1,o.optInt("question_number",50)));
    btn(o.optString("exam_name")+"\n"+o.optString("exam_date")+"  •  "+s+"/100",()->go(()->review(o.optString("id"))));
   }
   if(a.length()==0) text("No exams taken yet.",16);
  });
 }
 void review(String id){
  page("Answers");
  api("review",j("id",id),r->{
   JSONArray a=r.getJSONArray("rows");
   for(int i=0;i<a.length();i++){
    JSONObject q=a.getJSONObject(i); text((i+1)+". "+q.optString("question_name"),18);
    for(int n=1;n<=4;n++){
     String l=""+"abcd".charAt(n-1); boolean right=l.equals(q.optString("answer")), mine=l.equals(q.optString("mine"));
     TextView v=text(l+". "+q.optString("question_"+n)+(right?"  ✔":"")+(mine?"  (your answer)":""),16);
     if(right) v.setTextColor(0xff1a8f3c); else if(mine) v.setTextColor(0xffdd0000);
    }
   }
  });
 }
 void manage(String t,String parent){
  page("Manage "+t.replace("_information","").replace("_info","").replace('_',' '));
  api("list",j("t",t,"p",parent),r->{
   JSONArray a=r.getJSONArray("rows"), cols=r.getJSONArray("cols");
   String child=t.equals("course_guides_name")?"course_guides_information":t.equals("exam_type_info")?"exam_information":t.equals("exam_information")?"question_information":null;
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
