package dev.mmcrextra.integration.client.jei;
/** Geometry shared by rendering and hit-testing; only the five environmental condition families. */
public final class SensorRowLayout {
 public static final int COLUMNS=4,ROW_HEIGHT=10;
 public static int rows(int count){return (count+COLUMNS-1)/COLUMNS;}
 public static int height(int count){return rows(count)*ROW_HEIGHT;}
 public static Cell cell(int index,int left,int top,int width){
  int col=index%COLUMNS;int x=left+width*col/COLUMNS;int right=left+width*(col+1)/COLUMNS;
  return new Cell(x,top+index/COLUMNS*ROW_HEIGHT,right-x,ROW_HEIGHT);
 }
 public record Cell(int x,int y,int width,int height){
  public boolean contains(double px,double py){return px>=x&&px<x+width&&py>=y&&py<y+height;}
 }
}
