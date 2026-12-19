package com.shahriar.tagarena;
import java.util.*;
/** Original QR Code encoder (byte mode, error-correction level M, versions 1-10),
    written for TagArena AR profile QR codes. No external dependency, no fake pattern:
    Reed-Solomon ECC, block interleaving, mask selection and BCH format/version info
    follow ISO/IEC 18004. Verified during development by decoding the rendered matrix
    with an independent decoder (OpenCV) — see BUILD-REPORT.md.
    Returns modules[y][x], true = dark. Caller adds the quiet zone when drawing. */
public final class QrCode{
  // ECC level M tables, versions 1..10
  private static final int[] TOTAL_CW={26,44,70,100,134,172,196,242,292,346};
  private static final int[] EC_PER_BLOCK={10,16,26,18,24,16,18,22,22,26};
  private static final int[] NUM_BLOCKS={1,1,1,2,2,4,4,4,5,5};
  private static final int[][] ALIGN={
    {},{6,18},{6,22},{6,26},{6,30},{6,34},{6,22,38},{6,24,42},{6,26,46},{6,28,50}};
  private static final int[] REMAINDER_BITS={0,7,7,7,7,7,0,0,0,0};

  public static int dataCodewords(int version){
    return TOTAL_CW[version-1]-EC_PER_BLOCK[version-1]*NUM_BLOCKS[version-1];}
  public static int byteCapacity(int version){
    int lenBits=version<10?8:16;
    return (dataCodewords(version)*8-4-lenBits)/8;}
  /** Smallest version 1..10 that fits the UTF-8 bytes, or -1 if too long. */
  public static int versionFor(String text){
    if(text==null)return -1;
    int n=utf8(text).length;
    for(int v=1;v<=10;v++)if(n<=byteCapacity(v))return v;
    return -1;}
  public static boolean[][] encode(String text){
    int version=versionFor(text);
    if(version<0)return null;
    byte[] data=utf8(text);
    int dataCw=dataCodewords(version);
    // --- bit stream: byte mode + length + data + terminator + pad bytes
    BitBuf bb=new BitBuf();
    bb.append(0x4,4);
    bb.append(data.length,version<10?8:16);
    for(byte b:data)bb.append(b&0xFF,8);
    bb.append(0,Math.min(4,dataCw*8-bb.length()));
    bb.append(0,(8-bb.length()%8)%8);
    for(int pad=0xEC;bb.length()<dataCw*8;pad^=0xEC^0x11)bb.append(pad,8);
    byte[] dataBytes=bb.toBytes();
    // --- split into blocks, compute ECC, interleave
    int ecLen=EC_PER_BLOCK[version-1],numBlocks=NUM_BLOCKS[version-1];
    int shortLen=dataCw/numBlocks,longCount=dataCw%numBlocks;
    byte[][] blocks=new byte[numBlocks][];
    int k=0;
    for(int i=0;i<numBlocks;i++){
      int len=shortLen+(i>=numBlocks-longCount?1:0);
      byte[] block=Arrays.copyOfRange(dataBytes,k,k+len);k+=len;
      byte[] ecc=reedSolomon(block,ecLen);
      blocks[i]=new byte[len+ecLen];
      System.arraycopy(block,0,blocks[i],0,len);
      System.arraycopy(ecc,0,blocks[i],len,ecLen);}
    BitBuf result=new BitBuf();
    int maxData=shortLen+(longCount>0?1:0);
    for(int i=0;i<maxData;i++)for(int j=0;j<numBlocks;j++){
      int len=shortLen+(j>=numBlocks-longCount?1:0);
      if(i<len)result.append(blocks[j][i]&0xFF,8);}
    for(int i=0;i<ecLen;i++)for(int j=0;j<numBlocks;j++)
      result.append(blocks[j][blocks[j].length-ecLen+i]&0xFF,8);
    result.append(0,REMAINDER_BITS[version-1]);
    // --- matrix with best mask
    boolean[][] best=null;int bestPenalty=Integer.MAX_VALUE;
    for(int mask=0;mask<8;mask++){
      boolean[][] m=drawMatrix(version,result,mask);
      int pen=penalty(m);
      if(pen<bestPenalty){bestPenalty=pen;best=m;}}
    return best;}

  private static byte[] utf8(String s){
    try{return s.getBytes("UTF-8");}catch(Exception e){return new byte[0];}}

  private static final class BitBuf{
    private final List<Boolean> bits=new ArrayList<Boolean>();
    void append(int val,int len){
      for(int i=len-1;i>=0;i--)bits.add(((val>>>i)&1)!=0);}
    int length(){return bits.size();}
    boolean get(int i){return bits.get(i);}
    byte[] toBytes(){
      byte[] out=new byte[bits.size()/8];
      for(int i=0;i<bits.size();i++)if(bits.get(i))out[i>>>3]|=(byte)(1<<(7-(i&7)));
      return out;}}

  // Reed-Solomon over GF(256), primitive polynomial x^8+x^4+x^3+x^2+1 (0x11D)
  private static final int[] GF_EXP=new int[512],GF_LOG=new int[256];
  static{int x=1;for(int i=0;i<255;i++){GF_EXP[i]=x;GF_LOG[x]=i;
      x<<=1;if(x>=256)x^=0x11D;}
    for(int i=255;i<512;i++)GF_EXP[i]=GF_EXP[i-255];}
  private static int gfMul(int a,int b){
    return (a==0||b==0)?0:GF_EXP[GF_LOG[a]+GF_LOG[b]];}
  private static byte[] reedSolomon(byte[] data,int ecLen){
    // generator polynomial coefficients (highest degree first, leading 1 omitted in use)
    int[] gen=new int[ecLen];gen[ecLen-1]=1;
    int root=1;
    for(int i=0;i<ecLen;i++){
      for(int j=0;j<gen.length;j++){
        gen[j]=gfMul(gen[j],root);
        if(j+1<gen.length)gen[j]^=gen[j+1];}
      root=gfMul(root,2);}
    int[] rem=new int[ecLen];
    for(byte b:data){
      int factor=(b&0xFF)^rem[0];
      System.arraycopy(rem,1,rem,0,ecLen-1);rem[ecLen-1]=0;
      for(int i=0;i<ecLen;i++)rem[i]^=gfMul(gen[i],factor);}
    byte[] out=new byte[ecLen];
    for(int i=0;i<ecLen;i++)out[i]=(byte)rem[i];
    return out;}

  private static boolean[][] drawMatrix(int version,BitBuf data,int mask){
    int size=version*4+17;
    boolean[][] m=new boolean[size][size];
    boolean[][] fn=new boolean[size][size];
    // timing patterns
    for(int i=0;i<size;i++){
      setFn(m,fn,6,i,i%2==0);setFn(m,fn,i,6,i%2==0);}
    // finder patterns + separators
    drawFinder(m,fn,3,3);drawFinder(m,fn,size-4,3);drawFinder(m,fn,3,size-4);
    // alignment patterns
    int[] align=ALIGN[version-1];
    for(int i=0;i<align.length;i++)for(int j=0;j<align.length;j++){
      if(!((i==0&&j==0)||(i==0&&j==align.length-1)||(i==align.length-1&&j==0)))
        drawAlignment(m,fn,align[j],align[i]);}
    // reserve format info areas (filled after masking) + dark module
    drawFormat(m,fn,0);
    if(version>=7)drawVersion(m,fn,version);
    // data placement: zigzag in 2-column strips from bottom-right, skipping column 6
    int bitIdx=0;
    for(int right=size-1;right>=1;right-=2){
      if(right==6)right=5;
      for(int vert=0;vert<size;vert++){
        for(int j=0;j<2;j++){
          int x=right-j;
          boolean upward=((right+1)&2)==0;
          int y=upward?size-1-vert:vert;
          if(!fn[y][x]){
            boolean bit=bitIdx<data.length()&&data.get(bitIdx);
            bitIdx++;
            if(maskBit(mask,x,y))bit=!bit;
            m[y][x]=bit;}}}}
    drawFormat(m,fn,mask);
    return m;}
  private static void setFn(boolean[][] m,boolean[][] fn,int x,int y,boolean dark){
    if(x>=0&&x<m.length&&y>=0&&y<m.length){m[y][x]=dark;fn[y][x]=true;}}
  private static void drawFinder(boolean[][] m,boolean[][] fn,int cx,int cy){
    for(int dy=-4;dy<=4;dy++)for(int dx=-4;dx<=4;dx++){
      int dist=Math.max(Math.abs(dx),Math.abs(dy));
      setFn(m,fn,cx+dx,cy+dy,dist!=2&&dist!=4);}}
  private static void drawAlignment(boolean[][] m,boolean[][] fn,int cx,int cy){
    for(int dy=-2;dy<=2;dy++)for(int dx=-2;dx<=2;dx++)
      setFn(m,fn,cx+dx,cy+dy,Math.max(Math.abs(dx),Math.abs(dy))!=1);}
  private static void drawFormat(boolean[][] m,boolean[][] fn,int mask){
    int size=m.length;
    int data=mask; // ECC level M indicator bits = 00
    int rem=data;
    for(int i=0;i<10;i++)rem=(rem<<1)^(((rem>>>9)&1)*0x537);
    int bits=((data<<10)|rem)^0x5412;
    // first copy
    for(int i=0;i<=5;i++)setFn(m,fn,8,i,getBit(bits,i));
    setFn(m,fn,8,7,getBit(bits,6));
    setFn(m,fn,8,8,getBit(bits,7));
    setFn(m,fn,7,8,getBit(bits,8));
    for(int i=9;i<15;i++)setFn(m,fn,14-i,8,getBit(bits,i));
    // second copy
    for(int i=0;i<8;i++)setFn(m,fn,size-1-i,8,getBit(bits,i));
    for(int i=8;i<15;i++)setFn(m,fn,8,size-15+i,getBit(bits,i));
    setFn(m,fn,8,size-8,true);} // dark module
  private static void drawVersion(boolean[][] m,boolean[][] fn,int version){
    int size=m.length;
    int rem=version;
    for(int i=0;i<12;i++)rem=(rem<<1)^(((rem>>>11)&1)*0x1F25);
    int bits=(version<<12)|rem;
    for(int i=0;i<18;i++){
      boolean bit=getBit(bits,i);
      setFn(m,fn,size-11+i%3,i/3,bit);
      setFn(m,fn,i/3,size-11+i%3,bit);}}
  private static boolean getBit(int bits,int i){return ((bits>>>i)&1)!=0;}
  private static boolean maskBit(int mask,int x,int y){
    switch(mask){
      case 0:return (x+y)%2==0;
      case 1:return y%2==0;
      case 2:return x%3==0;
      case 3:return (x+y)%3==0;
      case 4:return (x/3+y/2)%2==0;
      case 5:return (x*y)%2+(x*y)%3==0;
      case 6:return ((x*y)%2+(x*y)%3)%2==0;
      case 7:return ((x+y)%2+(x*y)%3)%2==0;
      default:return false;}}
  // Mask penalty (ISO rules, simplified but faithful): runs, 2x2 blocks,
  // finder-like patterns, dark-module balance. Any mask is valid; lowest wins.
  private static int penalty(boolean[][] m){
    int size=m.length,pen=0;
    // runs in rows and columns
    for(int y=0;y<size;y++){
      pen+=runPenalty(m[y]);
      boolean[] col=new boolean[size];
      for(int x=0;x<size;x++)col[x]=m[x][y];
      pen+=runPenalty(col);}
    // 2x2 blocks
    for(int y=0;y<size-1;y++)for(int x=0;x<size-1;x++)
      if(m[y][x]==m[y][x+1]&&m[y][x]==m[y+1][x]&&m[y][x]==m[y+1][x+1])pen+=3;
    // finder-like pattern 1:1:3:1:1 with 4-module light space
    for(int y=0;y<size;y++){
      pen+=finderPenalty(m[y]);
      boolean[] col=new boolean[size];
      for(int x=0;x<size;x++)col[x]=m[x][y];
      pen+=finderPenalty(col);}
    // balance
    int dark=0;for(boolean[] row:m)for(boolean b:row)if(b)dark++;
    int total=size*size;
    int k=(int)Math.ceil(Math.abs(dark*20L-total*10L)/total)-1;
    if(k>0)pen+=k*10;
    return pen;}
  private static int runPenalty(boolean[] line){
    int pen=0,run=1;
    for(int i=1;i<=line.length;i++){
      if(i<line.length&&line[i]==line[i-1])run++;
      else{if(run>=5)pen+=3+(run-5);run=1;}}
    return pen;}
  private static int finderPenalty(boolean[] line){
    int pen=0,n=line.length;
    for(int i=0;i+6<n;i++){
      if(line[i]&&!line[i+1]&&line[i+2]&&line[i+3]&&line[i+4]&&!line[i+5]&&line[i+6]){
        boolean before=i>=4&&!line[i-1]&&!line[i-2]&&!line[i-3]&&!line[i-4];
        boolean after=i+10<n&&!line[i+7]&&!line[i+8]&&!line[i+9]&&!line[i+10];
        boolean edgeBefore=i<4,edgeAfter=i+7>=n;
        if(before||after||edgeBefore||edgeAfter)pen+=40;}}
    return pen;}
}
