package app.psychopad.training;

final class RosterGrid {
 static int vertical(int cursor,int cols,int count,boolean down){
  int column=cursor%cols;
  int last=column+((count-1-column)/cols)*cols;
  if(down)return cursor==last?column:cursor+cols;
  return cursor==column?last:cursor-cols;
 }
}
