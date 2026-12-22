package org.ronininc.input;
public final class SearchEditTest {
  static void expect(int actual,int expected){if(actual!=expected)throw new AssertionError(actual+" != "+expected);}
  public static void main(String[] a){
    expect(SearchEdit.start("abc",3,3,true),2);
    expect(SearchEdit.start("abc",0,0,true),0);
    expect(SearchEdit.start("abc",2,1,true),1);
    expect(SearchEdit.start("abc",1,2,false),1);
    expect(SearchEdit.start("a😀",3,3,true),1);
    expect(SearchEdit.start("abc",2,2,false),2);
    System.out.println("6/6 search cursor and Unicode deletion checks passed");
  }
}
