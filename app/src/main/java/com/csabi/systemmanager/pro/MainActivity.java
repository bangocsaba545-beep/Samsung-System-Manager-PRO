package com.csabi.systemmanager.pro;
import java.lang.Process;
import android.app.*; import android.os.*; import android.content.pm.PackageManager; import android.graphics.Color; import android.widget.*; import rikka.shizuku.Shizuku; import java.io.*;
public class MainActivity extends Activity {
 final Shizuku.OnBinderReceivedListener connected=()->runOnUiThread(()->{if(this.output!=null)this.output.setText("Shizuku csatlakoztatva. Kérj engedélyt!");});
 final Shizuku.OnBinderDeadListener disconnected=()->runOnUiThread(()->{if(this.output!=null)this.output.setText("Shizuku kapcsolat megszakadt.");});
 LinearLayout panel; TextView output; EditText input; boolean busy;
 final Shizuku.OnRequestPermissionResultListener listener=(code,result)->runOnUiThread(()->output.setText(result==PackageManager.PERMISSION_GRANTED?"Shizuku engedélyezve":"Engedély megtagadva"));
 public void onCreate(Bundle b){super.onCreate(b); Shizuku.addRequestPermissionResultListener(listener); ScrollView scroll=new ScrollView(this); panel=new LinearLayout(this); panel.setOrientation(1); panel.setPadding(24,48,24,32); panel.setBackgroundColor(0xff080e18); scroll.addView(panel); setContentView(scroll); TextView title=new TextView(this); title.setText("SYSTEM MANAGER PRO\nGalaxy Z Flip6"); title.setTextSize(26); title.setTextColor(0xff00cfff); panel.addView(title); button("Shizuku csatlakozás",()->{try{if(!Shizuku.pingBinder()) output.setText("Indítsd el a Shizukut!"); else if(Shizuku.checkSelfPermission()==0) run("id"); else Shizuku.requestPermission(1); Toast.makeText(this,"Shizuku kapcsolat ellenőrizve",Toast.LENGTH_LONG).show();}catch(Exception e){output.setText(e.toString());}});
 item("Rendszerinformáció","getprop ro.product.model; getprop ro.build.version.release; id"); item("RAM állapot","cat /proc/meminfo"); item("Memóriakorlátozó","cmd activity memory-limiter status"); item("Akkumulátor","dumpsys battery"); item("Hőmérséklet","dumpsys thermalservice"); item("Kijelző","wm size; wm density"); item("Hajlítható kijelző","cmd device_state print-states"); item("GPU","cmd gpu vkjson"); item("NPU","cmd npu info"); item("Telepített alkalmazások","pm list packages -3"); item("Letiltott alkalmazások","pm list packages -d"); item("Rendszerbeállítások","settings list global; settings list system; settings list secure"); item("Szolgáltatások","cmd -l"); input=new EditText(this); input.setHint("Haladó shell parancs"); input.setTextColor(Color.WHITE); panel.addView(input); button("Parancs futtatása",()->new AlertDialog.Builder(this).setTitle("Parancs jóváhagyása").setMessage(input.getText().toString()).setPositiveButton("Futtatás",(d,w)->run(input.getText().toString())).setNegativeButton("Mégse",null).show()); output=new TextView(this); output.setTextColor(Color.WHITE); output.setTextIsSelectable(true); output.setText("Csatlakozz a Shizukuhoz."); panel.addView(output); proModules(); Shizuku.addBinderReceivedListenerSticky(connected); Shizuku.addBinderDeadListener(disconnected); }
 void button(String s,Runnable r){Button b=new Button(this); b.setText(s); b.setTextColor(0xff00cfff); panel.addView(b); b.setOnClickListener(v->r.run());} void item(String s,String c){button(s,()->run(c));}
 void run(String c){if(busy)return; try{if(!Shizuku.pingBinder()||Shizuku.checkSelfPermission()!=0){output.setText("Shizuku engedély szükséges.");return;}}catch(Exception e){output.setText(e.toString());return;} busy=true; output.setText("Futtatás…"); new Thread(()->{String result; try{java.lang.reflect.Method m=Shizuku.class.getDeclaredMethod("newProcess",String[].class,String[].class,String.class); m.setAccessible(true); Process p=(Process)m.invoke(null,new String[]{"sh","-c",c+" 2>&1"},null,null); ByteArrayOutputStream bytes=new ByteArrayOutputStream(); Thread reader=new Thread(()->{try(InputStream in=p.getInputStream()){byte[] buf=new byte[4096]; int n; while((n=in.read(buf))!=-1){if(bytes.size()<250000)bytes.write(buf,0,n);}}catch(Exception ignored){}}); reader.start(); p.waitFor(); reader.join(2000); result=bytes.toString("UTF-8"); }catch(Exception e){result=e.toString();} final String msg=result; runOnUiThread(()->{busy=false;output.setText(msg);});}).start();}
 protected void onDestroy(){Shizuku.removeBinderReceivedListener(connected); Shizuku.removeBinderDeadListener(disconnected); Shizuku.removeRequestPermissionResultListener(listener);super.onDestroy();}

 void section(String name){
    TextView t=new TextView(this);
    t.setText(name);
    t.setTextSize(21);
    t.setTextColor(0xff00cfff);
    t.setPadding(0,30,0,12);
    panel.addView(t);
 }

 void ask(String title,String hint,
          java.util.function.Consumer<String> action){
    EditText e=new EditText(this);
    e.setHint(hint);
    new AlertDialog.Builder(this)
      .setTitle(title)
      .setView(e)
      .setPositiveButton("Végrehajtás",(d,w)->
          action.accept(e.getText().toString().trim()))
      .setNegativeButton("Mégse",null)
      .show();
 }


 void appAction(String title,String command){
    android.content.pm.PackageManager pm=getPackageManager();

    java.util.List<android.content.pm.ApplicationInfo> apps=
        pm.getInstalledApplications(
            android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS);

    apps.sort((a,b)->pm.getApplicationLabel(a).toString()
        .compareToIgnoreCase(pm.getApplicationLabel(b).toString()));

    java.util.ArrayList<String> labels=new java.util.ArrayList<>();
    java.util.ArrayList<String> packages=new java.util.ArrayList<>();

    for(android.content.pm.ApplicationInfo app:apps){
       if(app.packageName.equals(getPackageName()))continue;
       if(app.packageName.equals("moe.shizuku.privileged.api"))continue;
       labels.add(pm.getApplicationLabel(app).toString()
           +"\n"+app.packageName
           +(app.enabled?"":" [LETILTVA]"));
       packages.add(app.packageName);
    }

    LinearLayout box=new LinearLayout(this);
    box.setOrientation(1);

    EditText search=new EditText(this);
    search.setHint("Alkalmazás keresése...");
    box.addView(search);

    ListView list=new ListView(this);
    box.addView(list,new LinearLayout.LayoutParams(
        -1, (int)(400*getResources().getDisplayMetrics().density)));

    ArrayAdapter<String> adapter=new ArrayAdapter<>(
        this,android.R.layout.simple_list_item_1,labels);
    list.setAdapter(adapter);

    AlertDialog dialog=new AlertDialog.Builder(this)
       .setTitle(title)
       .setView(box)
       .setNegativeButton("Bezárás",null)
       .create();

    search.addTextChangedListener(new android.text.TextWatcher(){
       public void beforeTextChanged(CharSequence s,int st,int c,int a){}
       public void onTextChanged(CharSequence s,int st,int b,int c){
          adapter.getFilter().filter(s);
       }
       public void afterTextChanged(android.text.Editable e){}
    });

    list.setOnItemClickListener((parent,view,pos,id)->{
       String selected=adapter.getItem(pos);
       int index=labels.indexOf(selected);
       if(index<0)return;
       String pkg=packages.get(index);

       dialog.dismiss();

       new AlertDialog.Builder(this)
          .setTitle(title)
          .setMessage(selected+"\n\nBiztosan végrehajtod?")
          .setPositiveButton("Végrehajtás",(d,w)->run(command+pkg))
          .setNegativeButton("Mégse",null)
          .show();
    });

    dialog.show();
 }

 void proModules(){

    section("CPU / GPU / RAM");
    item("CPU információ","cat /proc/cpuinfo");
    item("CPU frekvenciák","cat /sys/devices/system/cpu/cpu*/cpufreq/scaling_cur_freq");
    item("Folyamatok","top -b -n 1");
    item("Memória részletesen","dumpsys meminfo");
    item("GPU diagnosztika","dumpsys gpu");

    section("GAME BOOSTER");
    item("Játékprofilok","cmd game help");
    appAction("Teljesítmény mód","cmd game mode performance ");
    appAction("Normál játékmód","cmd game mode standard ");
    appAction("Energiatakarékos játékmód","cmd game mode battery ");

    section("AKKUMULÁTOR");
    item("Energiahasználat","dumpsys batterystats");
    item("Energiatakarékosság BE","cmd power set-mode 1");
    item("Energiatakarékosság KI","cmd power set-mode 0");
    item("Töltési állapot","dumpsys battery");

    section("ALKALMAZÁSKEZELŐ");
    item("Összes csomag","pm list packages");
    item("Rendszeralkalmazások","pm list packages -s");
    appAction("Alkalmazás leállítása","am force-stop ");
    appAction("Alkalmazás letiltása","pm disable-user --user 0 ");
    appAction("Alkalmazás engedélyezése","pm enable --user 0 ");

    section("RENDSZERBEÁLLÍTÁSOK");
    button("Beállítás szerkesztése",()->{
       String[] groups={"global","secure","system"};
       new AlertDialog.Builder(this)
        .setTitle("Beállítás típusa")
        .setItems(groups,(d,i)->{
           String group=groups[i];
           ask("Beállítás neve","setting_key",key->{
              if(!key.matches("[a-zA-Z0-9_.-]+"))return;
              ask("Új érték","Érték",value->{
                 if(!value.matches("[a-zA-Z0-9_.,:/ -]+"))return;
                 run("settings put "+group+" "+key+" '"+value+
                     "'; settings get "+group+" "+key);
              });
           });
        }).show();
    });

    section("HÁLÓZAT");
    item("Wi-Fi információ","cmd wifi status");
    item("Hálózati interfészek","ip addr");
    item("Útválasztás","ip route");
    item("Kapcsolatok","dumpsys connectivity");

    section("SAMSUNG / FOLD");
    item("Kijelző információ","dumpsys display");
    item("Eszközállapot","cmd device_state print-states");
    item("Samsung szolgáltatások","service list");

    section("BIZTONSÁGI MENTÉS");
    item("Beállítások mentése",
      "mkdir -p /sdcard/Download/SystemManagerBackup; "+
      "settings list global | tee /sdcard/Download/SystemManagerBackup/global.txt; "+
      "settings list secure | tee /sdcard/Download/SystemManagerBackup/secure.txt; "+
      "settings list system | tee /sdcard/Download/SystemManagerBackup/system.txt");
 }
}
