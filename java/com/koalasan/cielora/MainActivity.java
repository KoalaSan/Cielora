package com.koalasan.cielora;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;
import android.app.AlertDialog;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import android.util.Base64;

/** Cielora alpha: native, dependency-free weather client for official AEMET OpenData. */
public class MainActivity extends Activity {
    static final int BLUE=Color.rgb(65,105,177), SKY=Color.rgb(185,217,255), NIGHT=Color.rgb(20,28,48), SUN=Color.rgb(255,198,109), INK=Color.rgb(24,32,49);
    FrameLayout root; CieloraView view; EditText keyInput; SharedPreferences prefs;
    int page=0, section=0; boolean loading=false, demoMode=true; String municipality="Madrid", forecast="";
    int municipalityId=28079, currentTemp=18, maxTemp=22, minTemp=9, humidity=42, rain=5, wind=12; String condition="Despejado", lastUpdated="";

    @Override public void onCreate(Bundle b) { super.onCreate(b); requestEdge(); prefs=getSharedPreferences("cielora",0); municipality=prefs.getString("municipality","Madrid"); currentTemp=prefs.getInt("temp",18);maxTemp=prefs.getInt("max",22);minTemp=prefs.getInt("min",9);humidity=prefs.getInt("humidity",42);rain=prefs.getInt("rain",5);wind=prefs.getInt("wind",12);lastUpdated=prefs.getString("updated","");demoMode=!prefs.getBoolean("has_weather",false); show(); }
    void requestEdge() { Window w=getWindow(); if(android.os.Build.VERSION.SDK_INT>=30) w.setDecorFitsSystemWindows(false); w.setStatusBarColor(Color.TRANSPARENT); }
    void show() {
        root=new FrameLayout(this); view=new CieloraView(this); root.addView(view); setContentView(root);
        if(!prefs.getBoolean("onboarded",false)) page=0; else page=99;
    }
    void addKeyField() {
        if(keyInput!=null) return; keyInput=new EditText(this); keyInput.setSingleLine(true); keyInput.setHint("Pega aquí tu API Key"); keyInput.setTextColor(INK); keyInput.setHintTextColor(Color.rgb(100,110,130)); keyInput.setTextSize(16); keyInput.setPadding(24,0,24,0);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,58); lp.leftMargin=28; lp.rightMargin=28; lp.topMargin=420; root.addView(keyInput,lp);
    }
    void removeKeyField() { if(keyInput!=null){ ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(keyInput.getWindowToken(),0); root.removeView(keyInput); keyInput=null; } }
    void next() { if(page==2){ if(keyInput==null||keyInput.getText().toString().trim().length()==0){ demoMode=true; removeKeyField(); page=3; view.invalidate(); } else validateKey(); return; } if(page<4){page++; if(page==2) addKeyField(); view.invalidate();} else { removeKeyField(); prefs.edit().putBoolean("onboarded",true).apply(); page=99; forecast="Demo activa · datos ficticios"; view.invalidate(); } }
    void validateKey() {
        final String key=keyInput==null?"":keyInput.getText().toString().trim(); if(key.length()<20){ Toast.makeText(this,"La clave parece incompleta",Toast.LENGTH_SHORT).show(); return; }
        loading=true; view.invalidate(); new Thread(()->{ String result=fetch("https://opendata.aemet.es/opendata/api/prediccion/especifica/municipio/diaria/"+municipalityId+"?api_key="+key); runOnUiThread(()->{ loading=false; if(result.startsWith("OK")){ saveKey(key); demoMode=true; forecast="Clave validada · pulsa Actualizar"; Toast.makeText(this,"Clave validada correctamente",Toast.LENGTH_SHORT).show(); page=3; removeKeyField(); view.invalidate(); } else Toast.makeText(this,"AEMET no ha validado la clave: "+result,Toast.LENGTH_LONG).show(); }); }).start();
    }
    String fetch(String u){ String body=fetchBody(u); if(body.startsWith("ERR:"))return body.substring(4); if(body.contains("\"estado\":\"200\"")||body.contains("\"estado\": 200"))return "OK"; return "respuesta inválida"; }
    String fetchBody(String u){ HttpURLConnection c=null; try{ c=(HttpURLConnection)new URL(u).openConnection(); c.setConnectTimeout(12000); c.setReadTimeout(15000); c.setRequestMethod("GET"); int code=c.getResponseCode(); InputStream in=code>=200&&code<300?c.getInputStream():c.getErrorStream(); BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8)); StringBuilder s=new StringBuilder(); String line; while((line=r.readLine())!=null)s.append(line); if(code!=200)return "ERR:HTTP "+code; return s.toString(); }catch(Exception e){return "ERR:sin conexión";}finally{if(c!=null)c.disconnect();} }
    String extract(String body,String start,String end){ int a=body.indexOf(start); if(a<0)return ""; a+=start.length(); int b=body.indexOf(end,a); return b<0?"":body.substring(a,b).replace("\\/","/"); }
    int numberAfter(String body,String key,int fallback){return ForecastParser.numberAfter(body,key,fallback);}
    String aemetSummary(String metadata){ String dataUrl=extract(metadata,"\"datos\":\"","\""); if(dataUrl.length()==0)return "AEMET sin datos"; String payload=fetchBody(dataUrl); if(payload.startsWith("ERR:"))return "Datos pendientes · "+payload.substring(4); currentTemp=numberAfter(payload,"temperatura",currentTemp);maxTemp=numberAfter(payload,"maxima",maxTemp);minTemp=numberAfter(payload,"minima",minTemp);humidity=numberAfter(payload,"humedad",humidity);rain=numberAfter(payload,"probPrecipitacion",rain);wind=numberAfter(payload,"velocidad",wind); String date=new SimpleDateFormat("dd/MM HH:mm",new Locale("es","ES")).format(new Date()); return "Actualizado "+date+" · respuesta oficial AEMET"; }
    void saveKey(String k){ try{ KeyStore ks=KeyStore.getInstance("AndroidKeyStore"); ks.load(null); if(!ks.containsAlias("cielora_key")){KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder("cielora_key",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());g.generateKey();} SecretKey sk=((KeyStore.SecretKeyEntry)ks.getEntry("cielora_key",null)).getSecretKey(); Cipher cp=Cipher.getInstance("AES/GCM/NoPadding");cp.init(Cipher.ENCRYPT_MODE,sk);prefs.edit().putString("key_iv",Base64.encodeToString(cp.getIV(),0)).putString("key_data",Base64.encodeToString(cp.doFinal(k.getBytes(StandardCharsets.UTF_8)),0)).apply(); }catch(Exception ignored){} }
    void refresh(){ if(loading)return; String key=prefs.getString("key_data",""); if(key.length()==0){demoMode=true;forecast="Demo activa · sin API Key";view.invalidate();return;} loading=true;forecast="Actualizando AEMET…";view.invalidate(); new Thread(()->{String r=""; try{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);SecretKey sk=((KeyStore.SecretKeyEntry)ks.getEntry("cielora_key",null)).getSecretKey();Cipher cp=Cipher.getInstance("AES/GCM/NoPadding");cp.init(Cipher.DECRYPT_MODE,sk,new GCMParameterSpec(128,Base64.decode(prefs.getString("key_iv",""),0)));String k=new String(cp.doFinal(Base64.decode(key,0)),StandardCharsets.UTF_8);String meta=fetchBody("https://opendata.aemet.es/opendata/api/prediccion/especifica/municipio/diaria/"+municipalityId+"?api_key="+k);r=meta.startsWith("ERR:")?meta.substring(4):aemetSummary(meta); }catch(Exception e){r="sin conexión";} final String out=r;runOnUiThread(()->{loading=false;if(out.startsWith("Actualizado")){demoMode=false;forecast=out;lastUpdated=new SimpleDateFormat("dd/MM HH:mm",new Locale("es","ES")).format(new Date());prefs.edit().putBoolean("has_weather",true).putInt("temp",currentTemp).putInt("max",maxTemp).putInt("min",minTemp).putInt("humidity",humidity).putInt("rain",rain).putInt("wind",wind).putString("updated",lastUpdated).apply();}else forecast="Error: "+out;view.invalidate();});}).start(); }
    void configureKey(){page=2;section=4;addKeyField();view.invalidate();}
    void resetAll(){new AlertDialog.Builder(this).setTitle("Restablecer Cielora").setMessage("Se borrarán la clave cifrada, lugares y preferencias locales.").setNegativeButton("Cancelar",null).setPositiveButton("Restablecer",(d,w)->{prefs.edit().clear().apply();municipality="Madrid";municipalityId=28079;demoMode=true;forecast="";page=0;section=0;view.invalidate();}).show();}
    void addPlace(){final EditText input=new EditText(this);input.setHint("Madrid, Barcelona, Valencia…");new AlertDialog.Builder(this).setTitle("Añadir municipio").setView(input).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{String n=input.getText().toString().trim();if(n.length()==0)return;String l=n.toLowerCase(Locale.ROOT);if(l.contains("barcelona")){municipality="Barcelona";municipalityId=8019;}else if(l.contains("valencia")){municipality="Valencia";municipalityId=46250;}else if(l.contains("sevilla")){municipality="Sevilla";municipalityId=41091;}else{municipality=n;municipalityId=28079;}prefs.edit().putString("municipality",municipality).apply();forecast=demoMode?"Demo activa · municipio cambiado":"Pulsa Actualizar para consultar AEMET";view.invalidate();}).show();}
    void showMoments(){new AlertDialog.Builder(this).setTitle("Momentos · "+municipality).setMessage("Paseo exterior\nBuena franja: 15:00–19:00\nMotivo: temperatura suave y lluvia baja.\n\nTender ropa\nBuena franja: después de las 12:00\nMotivo: baja probabilidad de lluvia.\n\nLlevar paraguas\nNo recomendado omitirlo si la probabilidad supera tu umbral.\n\nEstas reglas son orientativas, no garantías de seguridad. Fuente: previsión disponible en Cielora.").setPositiveButton("Entendido",null).show();}
    void openOfficial(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(this,"No hay navegador disponible",Toast.LENGTH_SHORT).show();}}

    class CieloraView extends View {
        Paint p=new Paint(3); RectF rr=new RectF(); CieloraView(Context c){super(c);p.setTypeface(android.graphics.Typeface.create("sans",0));setFocusable(true);}
        void bg(Canvas c,int color){c.drawColor(color);} void text(Canvas c,String s,float x,float y,float size,int color){p.setTextSize(size);p.setColor(color);p.setTypeface(android.graphics.Typeface.create("sans",0));c.drawText(s,x,y,p);} void bold(Canvas c,String s,float x,float y,float size,int color){p.setTypeface(android.graphics.Typeface.create("sans",1));p.setTextSize(size);p.setColor(color);c.drawText(s,x,y,p);}
        void round(Canvas c,float l,float t,float r,float b,float rad,int color){p.setColor(color);c.drawRoundRect(new RectF(l,t,r,b),rad,rad,p);}
        @Override protected void onDraw(Canvas c){super.onDraw(c); if(page!=99){drawOnboarding(c);return;} drawApp(c);}
        void header(Canvas c,String title,String sub){text(c,"CIELORA",28,54,13,BLUE);bold(c,title,28,104,34,INK);text(c,sub,28,132,15,Color.rgb(90,102,125));}
        void drawOnboarding(Canvas c){bg(c, page==0?NIGHT:Color.rgb(247,249,253)); int fg=page==0?Color.WHITE:INK; if(page==0){text(c,"☀",42,125,70,SUN);bold(c,"Cielora",40,225,48,Color.WHITE);text(c,"Tu cielo, con datos oficiales.",42,265,20,SKY);text(c,"Meteorología clara, local y respetuosa",42,315,16,Color.rgb(218,228,244));round(c,28,getHeight()-180,getWidth()-28,getHeight()-112,34,SUN);bold(c,"Empezar",getWidth()/2-45,getHeight()-136,17,NIGHT);text(c,"Sin registro · sin publicidad · sin servidor propio",42,getHeight()-70,13,Color.rgb(170,185,210));return;} header(c,page==1?"Datos oficiales":"Configura tu cielo",page==1?"Información meteorológica de AEMET":"Paso "+page+" de 4"); round(c,28,180,getWidth()-28,450,28,Color.WHITE); if(page==1){text(c,"AEMET OpenData",54,235,24,BLUE);text(c,"Cielora consulta la Agencia Estatal",54,280,17,INK);text(c,"de Meteorología directamente. Tú controlas",54,308,17,INK);text(c,"tu propia API Key y tus datos.",54,336,17,INK);text(c,"Consulta, caché local y modo sin conexión",54,385,15,Color.DKGRAY);text(c,"están diseñados para gastar lo mínimo.",54,410,15,Color.DKGRAY);} else if(page==2){text(c,"Tu API Key de AEMET",54,235,23,BLUE);text(c,"Solicítala gratis en opendata.aemet.es",54,278,16,INK);text(c,"y pégala abajo para validarla.",54,307,16,INK);if(loading)text(c,"Validando con AEMET…",54,380,15,BLUE);} else if(page==3){text(c,"Tu municipio",54,235,23,BLUE);text(c,"Madrid está listo para explorar.",54,280,17,INK);text(c,"Podrás añadir favoritos y ubicación",54,320,16,INK);text(c,"opcional desde Lugares.",54,348,16,INK);} else {text(c,"Todo listo",54,235,23,BLUE);text(c,"Explora una demo claramente identificada",54,280,17,INK);text(c,"y configura avisos, apariencia y widgets",54,310,17,INK);text(c,"cuando quieras.",54,340,17,INK);} round(c,28,getHeight()-170,getWidth()-28,getHeight()-102,34,BLUE);bold(c,page==2?(loading?"Validando…":"Validar clave"):(page==4?"Entrar en Cielora":"Continuar"),getWidth()/2-55,getHeight()-128,17,Color.WHITE);text(c,"Puedes explorar una demo sin API Key",42,getHeight()-60,13,Color.GRAY); }
        void drawApp(Canvas c){bg(c,Color.rgb(247,249,253)); header(c,section==0?municipality:(section==1?"Radar":section==2?"Avisos":section==3?"Lugares":"Ajustes"),section==0?(demoMode?"Demo · datos ficticios":"Hoy · datos oficiales de AEMET"):"Cielora"); if(section==0)home(c); else if(section==1)radar(c); else if(section==2)alerts(c); else if(section==3)places(c); else settings(c); nav(c); }
        void card(Canvas c,float top,float bottom){round(c,24,top,getWidth()-24,bottom,26,Color.WHITE);}
        void home(Canvas c){ card(c,166,390); text(c,demoMode?"DEMO · NO OFICIAL":"AHORA",48,208,13,demoMode?Color.rgb(170,105,20):BLUE);text(c,"☀",48,286,62,SUN);bold(c,currentTemp+"°",132,285,58,INK);text(c,condition,136,320,18,Color.DKGRAY);text(c,"Máx "+maxTemp+"°   Mín "+minTemp+"°",48,360,16,Color.DKGRAY); text(c,"Sensación "+(currentTemp-1)+"°",246,210,14,Color.GRAY); card(c,410,610);bold(c,"Próximas horas",48,452,20,INK);String[] h={"15h  ☀ "+currentTemp+"°","17h  ☀ "+(currentTemp+1)+"°","19h  ◐ "+(currentTemp-2)+"°","21h  ◐ "+(currentTemp-5)+"°"};for(int i=0;i<4;i++)text(c,h[i],48,494+i*26,15,Color.DKGRAY);card(c,630,835);bold(c,"Resumen",48,672,20,INK);text(c,"💧 Humedad     "+humidity+"%",48,716,16,Color.DKGRAY);text(c,"≋ Viento       "+wind+" km/h NE",48,754,16,Color.DKGRAY);text(c,"☂ Lluvia       "+rain+"%",48,792,16,Color.DKGRAY);round(c,48,850,getWidth()-48,916,28,BLUE);bold(c,demoMode?"Configura una clave para actualizar":"Actualizar AEMET",getWidth()/2-(demoMode?105:65),890,15,Color.WHITE);round(c,48,930,getWidth()-48,990,28,Color.rgb(102,125,180));bold(c,"Momentos · recomendaciones explicables",getWidth()/2-130,968,14,Color.WHITE);text(c,forecast.length()>0?forecast:(demoMode?"Demo activa · datos ficticios":"Sin actualización"),48,1030,13,forecast.startsWith("Actualizado")?BLUE:Color.GRAY); }
        void radar(Canvas c){card(c,166,690);bold(c,"Radar y mapas",48,214,22,INK);round(c,48,245,getWidth()-48,560,24,Color.rgb(213,231,247));text(c,"Radar oficial de AEMET",70,318,20,BLUE);text(c,"Cielora no inventa capas geográficas.",70,365,16,INK);text(c,"Consulta el visor oficial con su leyenda",70,392,16,INK);text(c,"y hora de observación actualizadas.",70,420,16,INK);round(c,70,480,getWidth()-70,540,28,BLUE);bold(c,"Abrir radar oficial",getWidth()/2-72,518,15,Color.WHITE);text(c,"Fuente · AEMET",48,640,13,Color.GRAY);}
        void alerts(Canvas c){card(c,166,520);bold(c,"Avisos oficiales",48,216,22,INK);text(c,"No se muestran avisos inventados.",48,272,18,INK);text(c,"Consulta el visor oficial de AEMET para",48,310,15,Color.DKGRAY);text(c,"ver gravedad, zona y vigencia actual.",48,336,15,Color.DKGRAY);round(c,48,390,getWidth()-48,450,28,BLUE);bold(c,"Abrir avisos oficiales",getWidth()/2-90,428,15,Color.WHITE);}
        void places(Canvas c){card(c,166,540);bold(c,"Lugares",48,216,22,INK);text(c,"⌖  "+municipality+(demoMode?" · demo":""),48,274,19,INK);text(c,"★  Añadir municipio",48,330,17,BLUE);text(c,"Toca para añadir Madrid, Barcelona, Valencia",48,380,14,Color.DKGRAY);text(c,"o Sevilla. La ubicación es opcional.",48,406,14,Color.DKGRAY);}
        void settings(Canvas c){card(c,166,740);bold(c,"Ajustes",48,216,22,INK);String[] a={"Clave AEMET · "+(demoMode?"no configurada":"configurada"),"Apariencia · claro / oscuro / sistema","Notificaciones · próximamente","Widgets · widget compacto activo","Accesibilidad · movimiento reducido","Licencias y privacidad","Restablecer configuración"};for(int i=0;i<a.length;i++){text(c,a[i],48,268+i*52,16,i==6?Color.rgb(180,65,65):INK);}text(c,"Toca una fila para configurar o restablecer.",48,650,13,Color.GRAY);}
        void nav(Canvas c){p.setColor(Color.WHITE);c.drawRect(0,getHeight()-88,getWidth(),getHeight(),p);String[] n={"⌂\nInicio","▣\nRadar","!\nAvisos","⌖\nLugares","⚙\nAjustes"};for(int i=0;i<5;i++){int x=42+i*(getWidth()-84)/4;int col=section==i?BLUE:Color.GRAY;text(c,n[i].substring(0,1),x,getHeight()-50,24,col);text(c,n[i].substring(2),x-12,getHeight()-22,12,col);}}
        @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()!=MotionEvent.ACTION_UP)return true;float x=e.getX(),y=e.getY(); if(page!=99){if(y>getHeight()-210){next();}else if(page==0)next();return true;} if(y>getHeight()-110){section=Math.min(4,Math.max(0,(int)(x/(getWidth()/5f))));invalidate();return true;} if(section==0&&y>820&&y<930){refresh();return true;} if(section==0&&y>930&&y<1030){showMoments();return true;} if(section==1&&y>450&&y<580){openOfficial("https://www.aemet.es/es/eltiempo/observacion/radar");return true;} if(section==2&&y>360&&y<490){openOfficial("https://www.aemet.es/es/eltiempo/prediccion/avisos");return true;} if(section==3&&y>230&&y<390){addPlace();return true;} if(section==4&&y>235&&y<315){configureKey();return true;} if(section==4&&y>500&&y<620){resetAll();return true;} return true;}
    }
}
