#include "android.cpp"
#include <iostream>
#include <sstream>
#include <set>
#include <fstream>
#include <numeric>
using namespace std;
// Decimal directions then letters for LP MP HP LK MK HK. Each symbol
// is held for two frames; optional xN holds the preceding input.
int stick(char c){
 static int bits[]={0,6,2,10,4,0,8,5,1,9};
 return c>='0'&&c<='9'?bits[c-'0']:0;
}
vector<int> pattern(string sequence){
 vector<int> pad;
 int last=0;
 for(size_t i=0;i<sequence.size();){
  int p=0;
  if(isdigit(sequence[i]))p=stick(sequence[i++]);
  while(i<sequence.size()&&sequence[i]>='a'&&sequence[i]<='f')p|=16<<(sequence[i++]-'a');
  int n=2;
  if(i<sequence.size()&&sequence[i]=='x'){
   i++;n=0;
   while(i<sequence.size()&&isdigit(sequence[i]))n=n*10+sequence[i++]-'0';
  }
  if(i<sequence.size()&&sequence[i]=='.')i++;
  else if(i<sequence.size()&&!isdigit(sequence[i]))throw runtime_error("bad "+sequence);
  pad.insert(pad.end(),n,p);
 }
 return pad;
}
#include "reference26.inc"
