import struct,re,sys
def parse(path):
    b=open(path,"rb").read(); out={}; pos=8; entries=0
    keyre=re.compile(rb"^[A-Za-z0-9_]{3,120}$")
    while pos < len(b)-2:
        L=b[pos]
        if 4<L<120:
            cand=b[pos+1:pos+1+L]
            if keyre.match(cand):
                key=cand.decode(); p=pos+1+L
                t=b[p]; p+=1; val=None
                if t==1:
                    v=0;sh=0
                    while True:
                        x=b[p];p+=1;v|=(x&0x7f)<<sh
                        if not x&0x80:break
                        sh+=7
                    val=v
                elif t==4:
                    val=struct.unpack("<f",b[p:p+4])[0];p+=4
                elif t in (0x0c,0x0d):
                    ln=b[p];p+=1;val=b[p:p+ln].decode("utf-8","replace");p+=ln
                if val is not None:
                    out[key]=val; entries+=1; pos=p; continue
        pos+=1
    return out,entries
d,n=parse(sys.argv[1])
print("entries",n)
for k in sorted(d): print("%-42s %r"%(k,d[k]))
