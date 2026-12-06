package com.nspay.reader;
public final class ApiConfig {
 private ApiConfig(){}
 public static final String BASE_URL="https://getway.nstopup.com";
 // Confirm these routes against the NS Topup backend before production use.
 public static final String LOGIN_URL=BASE_URL+"/api/device-connect";
 public static final String ADD_DATA_URL=BASE_URL+"/api/add-data";
}
