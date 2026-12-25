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
  picture();
  System.out.println("28 one-turn phone file and picture grant checks passed");
 }
 /** A camera picture uses the same one-turn, personal-Studio grant as a text file, and its own bytes prove its type. */
 static void picture(){
  byte[] jpeg=bytes(200,0xff,0xd8,0xff,0xe0), png=bytes(200,0x89,'P','N','G','\r','\n',0x1a,'\n');
  var grant=new PhoneFileGrant(jpeg);
  require(grant.consumePicture("orosolu",true)==null);
  require(grant.consumePicture("ronin",false)==null);
  require(grant.consume("ronin",true)==null);
  require(grant.consumePicture("ronin",true)==jpeg);
  require(grant.consumePicture("ronin",true)==null);
  require(new PhoneFileGrant("text").consumePicture("ronin",true)==null);
  require(PhoneFileGrant.PICTURE_CAPABILITY.equals("phone-picture-turn-v1")&&PhoneFileGrant.MAX_PICTURE_BYTES==8_000_000);
  require("image/jpeg".equals(PhoneFileGrant.pictureFormat(jpeg)));
  require("image/png".equals(PhoneFileGrant.pictureFormat(png)));
  require("image/jpeg".equals(PhoneFileGrant.pictureFormat(bytes(8_000_000,0xff,0xd8,0xff))));
  require(PhoneFileGrant.pictureFormat(bytes(8_000_001,0xff,0xd8,0xff))==null);
  require(PhoneFileGrant.pictureFormat(null)==null&&PhoneFileGrant.pictureFormat(new byte[0])==null);
  require(PhoneFileGrant.pictureFormat(bytes(3,0xff,0xd8,0xff))==null);
  require(PhoneFileGrant.pictureFormat(bytes(200,'G','I','F','8','9','a'))==null);
  require(PhoneFileGrant.pictureFormat(bytes(200,'R','I','F','F'))==null);
  require(PhoneFileGrant.pictureFormat(bytes(200,'%','P','D','F'))==null);
  require(PhoneFileGrant.pictureFormat(bytes(200,'<','s','v','g'))==null);
  require(PhoneFileGrant.pictureFormat(bytes(200,0x89,'P','N','G','\r','\n',0x1a,'x'))==null);
  require(refused(bytes(200,'G','I','F','8')));
  require(refused(bytes(8_000_001,0xff,0xd8,0xff)));
 }
 static boolean refused(byte[] picture){
  try{new PhoneFileGrant(picture);return false;}catch(IllegalArgumentException expected){return true;}
 }
 static byte[] bytes(int length,int... start){
  byte[] out=new byte[length];
  for(int i=0;i<start.length;i++)out[i]=(byte)start[i];
  return out;
 }
 static void require(boolean yes){if(!yes)throw new AssertionError();}
}
