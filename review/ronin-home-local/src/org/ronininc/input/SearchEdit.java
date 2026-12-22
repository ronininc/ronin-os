package org.ronininc.input;
final class SearchEdit {
  static final int CAP = 96;
  static int start(CharSequence text,int start,int end,boolean erase){
    int lo=Math.min(start,end);
    if(!erase || start!=end || lo==0)return lo;
    return Character.offsetByCodePoints(text,lo,-1);
  }
  private SearchEdit(){}
}
