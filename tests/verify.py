from PIL import Image,ImageChops
from pathlib import Path
def check(path):
    image=Image.open(path).convert('RGB')
    assert image.size==(2048,2160)
    for key,x,y,w in [('top',424,235,1200),('bottom',544,1216,960)]:
        raw=Image.open(path.with_name(path.stem.rsplit('_',1)[0]+'_'+key+'.png')).convert('RGB')
        assert raw.size==(w,720)
        assert not ImageChops.difference(raw,image.crop((x,y,x+w,y+720))).getbbox()
        assert max(raw.getextrema()[1])>20
    print(path,'PASS')
files=sorted(Path(__import__('sys').argv[1]).glob('DDS_*.png'))
for color in [('玄武黑','Black'),('幻影蓝','Blue'),('冰川白','White')]:
    check([f for f in files if f.stem.endswith(color)][-1])
key=Image.open('app/src/main/assets/key.png').convert('RGB')
for color in [('玄武黑','Black'),('幻影蓝','Blue'),('冰川白','White')]:
    f=[f for f in files if f.stem.endswith(color)][-1]
    result=Image.open(f).convert('RGB')
    errors=[]
    for y in range(30,60):
        for x in range(31,62):
            expected=key.getpixel((x,y))
            actual=result.getpixel((int(1683+(x-46)*1.52),int(1216+(y-44.5)*1.52)))
            errors.extend(abs(a-b) for a,b in zip(expected,actual))
    assert sum(errors)/len(errors)<4
    print(f,'key PASS',sum(errors)/len(errors))
