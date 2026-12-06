package com.nspay.reader;
import java.util.regex.*;
public final class PaymentParser {
 public static class Parsed {public String amount="",trx="";public boolean valid;}
 public static Parsed parse(String body){Parsed p=new Parsed();if(body==null)return p;String s=body.toLowerCase();boolean hint=s.contains("trxid")||s.contains("txnid")||s.contains("received")||s.contains("cash in")||s.contains("payment")||s.contains(" টাকা")||s.contains("tk");if(!hint)return p;
 Matcher a=Pattern.compile("(?:tk|bdt|৳|amount|received)\\s*[:=]?\\s*([0-9,]+(?:\\.[0-9]{1,2})?)",Pattern.CASE_INSENSITIVE).matcher(body);
 if(a.find())p.amount=a.group(1).replace(",","");else{Matcher b=Pattern.compile("([0-9,]+(?:\\.[0-9]{1,2})?)\\s*(?:tk|taka|৳)",Pattern.CASE_INSENSITIVE).matcher(body);if(b.find())p.amount=b.group(1).replace(",","");}
 Matcher t=Pattern.compile("(?:trxid|txnid|transaction\\s*id)\\s*[:=]?\\s*([A-Za-z0-9]+)",Pattern.CASE_INSENSITIVE).matcher(body);if(t.find())p.trx=t.group(1);
 p.valid=!p.amount.isEmpty()||!p.trx.isEmpty();return p;}
}
