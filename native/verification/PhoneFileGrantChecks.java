package org.ronininc.kingmaker.pixel;
public final class PhoneFileGrantChecks {
 public static void main(String[] args){
  var grant=new PhoneFileGrant("picked by the owner");
  require(grant.consume("orosolu",true)==null);
  require(grant.consume("ronin",false)==null);
  require(grant.consume("ronin",true).equals("picked by the owner"));
  require(grant.consume("ronin",true)==null);
  require(PhoneFileGrant.valid("a".repeat(6000)));
  require(!PhoneFileGrant.valid("a".repeat(6001)));
  require(!PhoneFileGrant.valid("é".repeat(3001)));
  require(!PhoneFileGrant.valid(" "));
  System.out.println("8 one-turn phone file grant checks passed");
 }
 static void require(boolean yes){if(!yes)throw new AssertionError();}
}
