package com.koalasan.cielora;

/** Small dependency-free helpers for defensive parsing of AEMET JSON payloads. */
public final class ForecastParser {
    private ForecastParser() {}
    public static String extract(String body, String start, String end) {
        int a=body.indexOf(start); if(a<0)return ""; a+=start.length(); int b=body.indexOf(end,a);
        return b<0?"":body.substring(a,b).replace("\\/","/");
    }
    public static int numberAfter(String body,String key,int fallback){
        int a=body.indexOf("\""+key+"\""); if(a<0)return fallback; a=body.indexOf(":",a); if(a<0)return fallback;
        int b=a+1; while(b<body.length()&&(body.charAt(b)==' '||body.charAt(b)=='\"'))b++;
        StringBuilder n=new StringBuilder(); while(b<body.length()&&((body.charAt(b)>='0'&&body.charAt(b)<='9')||body.charAt(b)=='-'))n.append(body.charAt(b++));
        try{return Integer.parseInt(n.toString());}catch(Exception e){return fallback;}
    }
}
