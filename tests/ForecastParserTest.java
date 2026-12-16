package com.koalasan.cielora;

public final class ForecastParserTest {
    public static void main(String[] args) {
        String metadata="{\"estado\":200,\"datos\":\"https:\\/\\/opendata.aemet.es\\/datos\"}";
        require("https://opendata.aemet.es/datos".equals(ForecastParser.extract(metadata,"\"datos\":\"","\"")),"metadata URL");
        String payload="{\"temperatura\":22,\"maxima\":25,\"minima\":14,\"humedad\":51}";
        require(ForecastParser.numberAfter(payload,"temperatura",0)==22,"temperature");
        require(ForecastParser.numberAfter(payload,"maxima",0)==25,"maximum");
        require(ForecastParser.numberAfter(payload,"missing",7)==7,"fallback");
        System.out.println("ForecastParserTest OK");
    }
    static void require(boolean ok,String name){if(!ok)throw new AssertionError(name);}
}
