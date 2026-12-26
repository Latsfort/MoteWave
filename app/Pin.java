package fr.thor.wiilien;
final class Pin {
 static byte[] from(String address) {
   if (!address.matches("(?i)([a-f0-9]{2}:){5}[a-f0-9]{2}") ||
       address.equals("02:00:00:00:00:00") || address.replace(":","").matches("0+"))
     throw new IllegalArgumentException();
   byte[] bytes=new byte[6];
   String[] parts=address.split(":");
   for(int i=0;i<6;i++) bytes[i]=(byte)Integer.parseInt(parts[5-i],16);
   return bytes;
 }
}
