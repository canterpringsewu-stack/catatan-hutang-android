package id.catatanhutang.app;

import android.content.Context;
import android.webkit.JavascriptInterface;
import org.json.JSONArray;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AndroidStorageBridge {
  private final Context context; private final DebtDbHelper db;
  AndroidStorageBridge(Context c, DebtDbHelper helper) { context=c; db=helper; }
  private String now(){ return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US).format(new Date()); }
  @JavascriptInterface public String loadDebts(){ return db.read(); }
  @JavascriptInterface public boolean saveDebts(String json){ return persist(json); }
  @JavascriptInterface public boolean importDebts(String json){ return persist(json); }
  private synchronized boolean persist(String json){
    try {
      JSONArray arr=new JSONArray(json);
      String stamp=now();
      // Tulis database terlebih dahulu; backup dibuat hanya setelah transaksi SQLite berhasil.
      db.write(arr.toString(),stamp);
      File latest=new File(context.getFilesDir(),"backup_latest.json");
      File previous=new File(context.getFilesDir(),"backup_previous.json");
      if(latest.exists()) copy(latest,previous);
      try { writeBackup("backup_latest.json",arr.toString(),stamp); } catch(Exception backupError) { /* database utama sudah tersimpan */ }
      return true;
    } catch(Exception e){ return false; }
  }
  private void writeBackup(String name,String json,String stamp)throws Exception{
    String payload="{\"app\":\"Catatan Hutang\",\"formatVersion\":1,\"backupAt\":\""+stamp+"\",\"debts\":"+json+"}";
    File f=new File(context.getFilesDir(),name);
    try(FileOutputStream out=new FileOutputStream(f)){ out.write(payload.getBytes(StandardCharsets.UTF_8)); out.getFD().sync(); }
  }
  private void copy(File a,File b)throws Exception{ try(InputStream in=new FileInputStream(a);OutputStream out=new FileOutputStream(b)){byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)out.write(buf,0,n);out.flush();} }
  @JavascriptInterface public String backupInfo(){
    File a=new File(context.getFilesDir(),"backup_latest.json"), b=new File(context.getFilesDir(),"backup_previous.json");
    return "{\"count\":"+(a.exists()?1:0)+(b.exists()?1:0)+",\"last\":\""+(a.exists()?new Date(a.lastModified()).toString():"")+"\"}";
  }
}
